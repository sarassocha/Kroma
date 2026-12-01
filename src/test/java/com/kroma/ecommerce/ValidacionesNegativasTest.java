package com.kroma.ecommerce;

import com.kroma.ecommerce.model.Pedido;
import com.kroma.ecommerce.model.Producto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas de camino negativo y de concurrencia (4.2).
 * Cubren el rechazo explicito de entradas invalidas y la integridad
 * del inventario cuando dos hilos compiten por el mismo stock.
 */
class ValidacionesNegativasTest {

    // ---------- Producto: rechazos RD02 ----------

    @Test
    @DisplayName("Producto rechaza precio cero o negativo")
    void productoRechazaPrecioInvalido() {
        Producto p = productoValido();
        p.setPrecio(0);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, p::validar);
        assertTrue(ex.getMessage().contains("precio"), "Debe indicar el problema de precio.");
    }

    @Test
    @DisplayName("Producto rechaza stock negativo")
    void productoRechazaStockNegativo() {
        Producto p = productoValido();
        p.setStock(-5);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, p::validar);
        assertTrue(ex.getMessage().contains("stock"));
    }

    @Test
    @DisplayName("Producto rechaza nombre demasiado corto")
    void productoRechazaNombreCorto() {
        Producto p = productoValido();
        p.setNombre("AB");
        assertThrows(IllegalArgumentException.class, p::validar);
    }

    @Test
    @DisplayName("Producto rechaza ingrediente prohibido (RD02)")
    void productoRechazaIngredienteProhibido() {
        Producto p = productoValido();
        p.setDescripcionIngredientes("Formula con parabenos y Vitamina E.");
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, p::validar);
        assertTrue(ex.getMessage().toLowerCase().contains("prohibido"));
    }

    @Test
    @DisplayName("descontarStock rechaza cantidad mayor al inventario")
    void descontarStockRechazaCantidadExcesiva() {
        Producto p = productoValido();
        p.setStock(3);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> p.descontarStock(4));
        assertTrue(ex.getMessage().contains("Stock insuficiente"));
        assertEquals(3, p.getStock(), "El stock no debe cambiar tras un rechazo.");
    }

    @Test
    @DisplayName("descontarStock rechaza cantidad no positiva")
    void descontarStockRechazaCantidadCero() {
        Producto p = productoValido();
        assertThrows(IllegalArgumentException.class, () -> p.descontarStock(0));
        assertThrows(IllegalArgumentException.class, () -> p.descontarStock(-1));
    }

    // ---------- Pedido: rechazos RD01 ----------

    @Test
    @DisplayName("Pedido rechaza carrito vacio")
    void pedidoRechazaCarritoVacio() {
        Pedido pedido = new Pedido();
        pedido.setDatosCliente(new Pedido.DatosCliente("Camila Rojas", "1020304050", "camila@ejemplo.com.co", "3001234567"));
        pedido.setDireccionEntrega(new Pedido.DireccionEntrega("Calle 100 #15-20", "Bogota", "Cundinamarca", ""));
        pedido.setAceptoLey1480(true);
        pedido.setTipoEmpaqueSostenible("Bolsa compostable");
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, pedido::validar);
        assertTrue(ex.getMessage().toLowerCase().contains("carrito"));
    }

    @Test
    @DisplayName("Pedido rechaza no aceptar la Ley 1480 (RD01)")
    void pedidoRechazaLey1480NoAceptada() {
        Pedido pedido = pedidoConUnItem();
        pedido.setAceptoLey1480(false);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, pedido::validar);
        assertTrue(ex.getMessage().contains("RD01"));
    }

    @Test
    @DisplayName("Pedido rechaza empaque sostenible vacio (RF07)")
    void pedidoRechazaEmpaqueVacio() {
        Pedido pedido = pedidoConUnItem();
        pedido.setTipoEmpaqueSostenible("");
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, pedido::validar);
        assertTrue(ex.getMessage().contains("RF07"));
    }

    @Test
    @DisplayName("Pedido rechaza datos de cliente incompletos")
    void pedidoRechazaClienteIncompleto() {
        Pedido pedido = pedidoConUnItem();
        pedido.setDatosCliente(new Pedido.DatosCliente("", "", "correo-invalido", ""));
        assertThrows(IllegalArgumentException.class, pedido::validar);
    }

    // ---------- Pedido: reglas de envio ----------

    @Test
    @DisplayName("Envio gratis desde el umbral configurado")
    void envioGratisSobreUmbral() {
        assertEquals(0L, Pedido.calcularCostoEnvio("Antioquia", Pedido.ENVIO_GRATIS_DESDE));
    }

    @Test
    @DisplayName("Envio usa tarifa por departamento y tarifa nacional por defecto")
    void envioUsaTarifasPorDepartamento() {
        assertEquals(8_900L, Pedido.calcularCostoEnvio("Cundinamarca", 100_000L));
        assertEquals(Pedido.TARIFA_NACIONAL_ESTANDAR, Pedido.calcularCostoEnvio("Amazonas", 100_000L));
    }

    @Test
    @DisplayName("Plazo de garantia expira a los 8 dias")
    void plazoGarantiaExpira() {
        Pedido pedido = new Pedido();
        Instant entrega = Instant.parse("2026-01-01T00:00:00Z");
        pedido.setFechaEntregaReal(entrega);
        assertTrue(pedido.estaEnPlazoGarantia(entrega.plusSeconds(6 * 24 * 3600)), "A los 6 dias debe estar en plazo.");
        assertFalse(pedido.estaEnPlazoGarantia(entrega.plusSeconds(8 * 24 * 3600)), "A los 8 dias debe estar fuera de plazo.");
    }

    // ---------- Concurrencia sobre el stock ----------

    @Test
    @DisplayName("Dos hilos compitiendo por stock: nunca se vende de mas")
    void concurrenciaNoSobrevendeStock() throws InterruptedException {
        Producto producto = productoValido();
        producto.setStock(10);

        int hilos = 8;
        int unidadesPorHilo = 3;
        AtomicInteger exitos = new AtomicInteger();
        CountDownLatch inicio = new CountDownLatch(1);
        CountDownLatch fin = new CountDownLatch(hilos);
        ExecutorService pool = Executors.newFixedThreadPool(hilos);

        for (int i = 0; i < hilos; i++) {
            pool.submit(() -> {
                try {
                    inicio.await();
                    synchronized (producto) {
                        producto.descontarStock(unidadesPorHilo);
                    }
                    exitos.incrementAndGet();
                } catch (IllegalArgumentException | InterruptedException e) {
                    // Rechazo esperado cuando no queda stock suficiente.
                } finally {
                    fin.countDown();
                }
            });
        }

        inicio.countDown();
        assertTrue(fin.await(10, TimeUnit.SECONDS), "Los hilos deben terminar a tiempo.");
        pool.shutdown();

        // 10 unidades / 3 por hilo = maximo 3 hilos con exito, stock final 1.
        assertEquals(3, exitos.get(), "Solo 3 de 8 hilos deben lograr descontar stock.");
        assertEquals(1, producto.getStock(), "El stock final debe ser 1, nunca negativo.");
        assertTrue(producto.getStock() >= 0, "El stock jamas debe quedar negativo.");
    }

    // ---------- Helpers ----------

    private Producto productoValido() {
        Producto p = new Producto();
        p.setCodigo("KRM-TEST-01");
        p.setNombre("Base Serum Skin-First");
        p.setDescripcionCorta("Serum hidratante de acabado natural.");
        p.setDescripcionIngredientes("Escualano vegetal, Vitamina E, Mica etica no abrasiva.");
        p.setCategoria("Rostro");
        p.setPrecio(89000);
        p.setStock(10);
        return p;
    }

    private Pedido pedidoConUnItem() {
        Pedido pedido = new Pedido();
        pedido.setDatosCliente(new Pedido.DatosCliente("Camila Rojas", "1020304050", "camila@ejemplo.com.co", "3001234567"));
        pedido.setDireccionEntrega(new Pedido.DireccionEntrega("Calle 100 #15-20", "Bogota", "Cundinamarca", ""));
        pedido.getItems().add(new com.kroma.ecommerce.model.DetallePedido(
                "prod-1", "KRM-TEST-01", "Base Serum Skin-First", "Nude", "#E8B4A0", 2, 89000));
        pedido.setAceptoLey1480(true);
        pedido.setTipoEmpaqueSostenible("Bolsa compostable");
        return pedido;
    }
}
