package com.kroma.ecommerce;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.kroma.ecommerce.exception.RecursoNoEncontradoException;
import com.kroma.ecommerce.exception.ReglaNegocioException;
import com.kroma.ecommerce.model.ItemCarrito;
import com.kroma.ecommerce.model.Pedido;
import com.kroma.ecommerce.model.Producto;
import com.kroma.ecommerce.model.repository.PedidoRepository;
import com.kroma.ecommerce.model.repository.ProductoRepository;
import com.kroma.ecommerce.service.CarritoService;
import com.kroma.ecommerce.service.GarantiaService;
import com.kroma.ecommerce.service.PedidoService;
import com.kroma.ecommerce.service.ProductoService;

/**
 * Pruebas de la capa de servicios introducida en el refactor de modularidad.
 *
 * Verifican que la logica que antes vivia en los controladores (bolsa de
 * compras, checkout, descuento de stock, parseo de paleta) funciona igual
 * ahora que esta aislada en servicios.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:kroma_serv_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ServiciosRefactorTest {

    @Autowired private CarritoService carritoService;
    @Autowired private PedidoService pedidoService;
    @Autowired private ProductoService productoService;
    @Autowired private GarantiaService garantiaService;
    @Autowired private ProductoRepository productoRepo;
    @Autowired private PedidoRepository pedidoRepo;
    @Autowired private MockMvc mockMvc;

    // --------------------------------------------------- CarritoService

    @Test
    @DisplayName("CarritoService agrega un producto y calcula el resumen")
    void carritoAgregaYResume() {
        List<ItemCarrito> bolsa = new ArrayList<>();
        Producto prod = productoService.catalogoActivo().get(0);

        var resumen = carritoService.agregar(bolsa, prod.getId(), 2, null, null);

        assertThat(bolsa).hasSize(1);
        assertThat(resumen.get("cantidadTotal")).isEqualTo(2);
        assertThat((Long) resumen.get("subtotal")).isEqualTo(prod.getPrecio() * 2);
    }

    @Test
    @DisplayName("CarritoService fusiona items con el mismo producto y tono")
    void carritoFusionaMismoTono() {
        List<ItemCarrito> bolsa = new ArrayList<>();
        Producto prod = productoService.catalogoActivo().get(0);

        carritoService.agregar(bolsa, prod.getId(), 1, null, null);
        carritoService.agregar(bolsa, prod.getId(), 2, null, null);

        assertThat(bolsa).hasSize(1);
        assertThat(bolsa.get(0).getCantidad()).isEqualTo(3);
    }

    @Test
    @DisplayName("CarritoService rechaza un producto inexistente con 404 de dominio")
    void carritoProductoInexistente() {
        assertThatThrownBy(() -> carritoService.agregar(new ArrayList<>(), "no-existe", 1, null, null))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    @DisplayName("CarritoService rechaza cantidad superior al stock")
    void carritoRechazaSobregiro() {
        Producto prod = productoService.catalogoActivo().get(0);
        assertThatThrownBy(() -> carritoService.agregar(new ArrayList<>(), prod.getId(), 9999, null, null))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    @DisplayName("CarritoService elimina el item cuando la cantidad baja a cero")
    void carritoCantidadCeroElimina() {
        List<ItemCarrito> bolsa = new ArrayList<>();
        Producto prod = productoService.catalogoActivo().get(0);
        carritoService.agregar(bolsa, prod.getId(), 1, null, null);
        String tono = bolsa.get(0).getTonoSeleccionado();

        carritoService.actualizarCantidad(bolsa, prod.getId(), tono, 0);

        assertThat(bolsa).isEmpty();
    }

    // ---------------------------------------------------- PedidoService

    @Test
    @DisplayName("PedidoService confirma la compra y descuenta el stock exacto")
    void checkoutDescuentaStock() {
        Producto prod = productoService.catalogoActivo().get(0);
        int stockInicial = prod.getStock();
        List<ItemCarrito> bolsa = new ArrayList<>();
        carritoService.agregar(bolsa, prod.getId(), 2, null, null);

        PedidoService.DatosCheckout datos = new PedidoService.DatosCheckout(
                "Camila Restrepo", "1020304050", "camila@ejemplo.com.co", "3001234567",
                "Calle 10 # 43-12", "Medellín", "Antioquia", "",
                "Tarjeta", "Caja reciclada", true);

        Pedido guardado = pedidoService.confirmar(bolsa, datos, null);

        assertThat(guardado.getNumeroPedido()).startsWith("KRM-");
        assertThat(guardado.getTotal()).isGreaterThan(0);
        assertThat(bolsa).isEmpty();
        assertThat(productoRepo.findById(prod.getId()).orElseThrow().getStock())
                .isEqualTo(stockInicial - 2);
        assertThat(pedidoRepo.findById(guardado.getId())).isPresent();
    }

    @Test
    @DisplayName("Checkout rechazado no descuenta stock (Ley 1480 no aceptada)")
    void checkoutRechazadoNoTocaStock() {
        Producto prod = productoService.catalogoActivo().get(0);
        int stockInicial = prod.getStock();
        List<ItemCarrito> bolsa = new ArrayList<>();
        carritoService.agregar(bolsa, prod.getId(), 2, null, null);

        PedidoService.DatosCheckout datos = new PedidoService.DatosCheckout(
                "Camila Restrepo", "1020304050", "camila@ejemplo.com.co", "3001234567",
                "Calle 10 # 43-12", "Medellín", "Antioquia", "",
                "Tarjeta", "Caja reciclada", false);

        // La entidad lanza IllegalArgumentException; el manejador global la traduce a 400.
        assertThatThrownBy(() -> pedidoService.confirmar(bolsa, datos, null))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(productoRepo.findById(prod.getId()).orElseThrow().getStock())
                .isEqualTo(stockInicial);
        assertThat(bolsa).isNotEmpty();
    }

    @Test
    @DisplayName("Checkout con la bolsa vacia se rechaza")
    void checkoutBolsaVacia() {
        PedidoService.DatosCheckout datos = new PedidoService.DatosCheckout(
                "X", "1", "x@y.co", "300", "Calle 1", "Bogotá", "Cundinamarca", "",
                "Tarjeta", "Caja", true);
        assertThatThrownBy(() -> pedidoService.confirmar(new ArrayList<>(), datos, null))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    @DisplayName("Cambiar el pedido a Entregado fija la fecha de entrega real")
    void estadoEntregadoFijaFecha() {
        Pedido pedido = pedidoService.todos().get(0);
        Pedido actualizado = pedidoService.cambiarEstado(pedido.getId(), "Entregado");
        assertThat(actualizado.getFechaEntregaReal()).isNotNull();
    }

    // -------------------------------------------------- GarantiaService

    @Test
    @DisplayName("GarantiaService rechaza un pedido inexistente")
    void garantiaPedidoInexistente() {
        assertThatThrownBy(() -> garantiaService.radicar("no-existe", null, "X", null, null, null))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    // ------------------------------------------- flujo HTTP completo

    @Test
    @DisplayName("Flujo real: agregar al carrito por API y confirmar el checkout por formulario")
    @SuppressWarnings("unchecked")
    void flujoCompletoPorHttp() throws Exception {
        MockHttpSession sesion = new MockHttpSession();
        Producto prod = productoService.catalogoActivo().get(0);

        mockMvc.perform(post("/api/carrito/agregar")
                        .session(sesion)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productoId\":\"" + prod.getId() + "\",\"cantidad\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true));

        mockMvc.perform(post("/checkout")
                        .session(sesion)
                        .param("nombre", "Camila Restrepo")
                        .param("cedula", "1020304050")
                        .param("correo", "camila@ejemplo.com.co")
                        .param("telefono", "3001234567")
                        .param("direccion", "Calle 10 # 43-12")
                        .param("ciudad", "Medellin")
                        .param("departamento", "Antioquia")
                        .param("notas", "")
                        .param("metodoPago", "Tarjeta")
                        .param("tipoEmpaqueSostenible", "Caja reciclada")
                        .param("aceptoLey1480", "true"))
                .andExpect(status().isOk());

        List<ItemCarrito> bolsa = (List<ItemCarrito>) sesion.getAttribute("carrito");
        assertThat(carritoService.cantidadTotal(bolsa)).isZero();
        assertThat(sesion.getAttribute("ultimoCorreoPedido")).isEqualTo("camila@ejemplo.com.co");
    }
}
