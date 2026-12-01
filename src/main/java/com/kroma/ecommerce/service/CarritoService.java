package com.kroma.ecommerce.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.kroma.ecommerce.exception.RecursoNoEncontradoException;
import com.kroma.ecommerce.exception.ReglaNegocioException;
import com.kroma.ecommerce.model.ItemCarrito;
import com.kroma.ecommerce.model.Producto;
import com.kroma.ecommerce.model.repository.ProductoRepository;

/**
 * Logica de la bolsa de compras.
 *
 * Antes vivia en PedidoController: buscar el producto, decidir el tono por
 * defecto, fusionar items con el mismo tono y validar el stock. El controlador
 * solo recibe la peticion y devuelve la respuesta; las reglas estan aqui.
 */
@Service
public class CarritoService {

    private final ProductoRepository productoRepo;

    public CarritoService(ProductoRepository productoRepo) {
        this.productoRepo = productoRepo;
    }

    /** Agrega una unidad (o suma cantidad) a la bolsa. */
    public Map<String, Object> agregar(List<ItemCarrito> carrito, String productoId, int cantidad,
                                       String tonoRequest, String hexRequest) {
        Producto prod = productoActivo(productoId);

        if (prod.getStock() < cantidad) {
            throw new ReglaNegocioException("Solo hay " + prod.getStock() + " unidades disponibles.");
        }

        String tonoFinal = tonoEfectivo(tonoRequest, prod);
        String hexFinal = hexEfectivo(hexRequest, prod);

        Optional<ItemCarrito> existente = buscarItem(carrito, prod.getId(), tonoFinal);
        if (existente.isPresent()) {
            ItemCarrito item = existente.get();
            if (item.getCantidad() + cantidad > prod.getStock()) {
                throw new ReglaNegocioException("Stock maximo alcanzado (" + prod.getStock() + " unidades).");
            }
            item.setCantidad(item.getCantidad() + cantidad);
        } else {
            carrito.add(new ItemCarrito(prod.getId(), prod.getCodigo(), prod.getNombre(),
                    prod.getImagenUrl(), tonoFinal, hexFinal, prod.getPrecio(), cantidad));
        }

        Map<String, Object> resumen = resumen(carrito);
        resumen.put("mensaje", "Producto agregado a tu bolsa Kroma.");
        return resumen;
    }

    /** Fija la cantidad de un item. Cantidad <= 0 lo elimina de la bolsa. */
    public void actualizarCantidad(List<ItemCarrito> carrito, String productoId, String tono, int cantidad) {
        ItemCarrito item = buscarItem(carrito, productoId, tono == null ? "" : tono)
                .orElseThrow(() -> new RecursoNoEncontradoException("Item no encontrado en la bolsa."));

        if (cantidad <= 0) {
            carrito.remove(item);
            return;
        }

        productoRepo.findById(productoId).ifPresent(prod -> {
            if (cantidad > prod.getStock()) {
                throw new ReglaNegocioException("Stock disponible: " + prod.getStock());
            }
        });
        item.setCantidad(cantidad);
    }

    /** Quita un item de la bolsa (idempotente: si no esta, no falla). */
    public void eliminar(List<ItemCarrito> carrito, String productoId, String tono) {
        carrito.removeIf(i -> i.getProductoId().equals(productoId)
                && i.getTonoSeleccionado().equals(tono));
    }

    public long subtotal(List<ItemCarrito> carrito) {
        return carrito.stream().mapToLong(ItemCarrito::getSubtotal).sum();
    }

    public int cantidadTotal(List<ItemCarrito> carrito) {
        return carrito.stream().mapToInt(ItemCarrito::getCantidad).sum();
    }

    /** Estructura que consume el JavaScript del catalogo: items, subtotal y cantidad total. */
    public Map<String, Object> resumen(List<ItemCarrito> carrito) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("items", carrito);
        res.put("subtotal", subtotal(carrito));
        res.put("cantidadTotal", cantidadTotal(carrito));
        return res;
    }

    /** Variante con mensaje, para las respuestas que confirman una accion. */
    public Map<String, Object> resumenConMensaje(List<ItemCarrito> carrito, String mensaje) {
        Map<String, Object> res = resumen(carrito);
        res.put("mensaje", mensaje);
        return res;
    }

    // ---------------------------------------------------------------- apoyo

    private Producto productoActivo(String productoId) {
        Producto prod = productoRepo.findById(productoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Producto no disponible en el catalogo."));
        if (!prod.isActivo()) {
            throw new RecursoNoEncontradoException("Producto no disponible en el catalogo.");
        }
        return prod;
    }

    private Optional<ItemCarrito> buscarItem(List<ItemCarrito> carrito, String productoId, String tono) {
        return carrito.stream()
                .filter(i -> i.getProductoId().equals(productoId) && i.getTonoSeleccionado().equals(tono))
                .findFirst();
    }

    /** Si el cliente no eligio tono, se usa el primero de la paleta o un valor universal. */
    static String tonoEfectivo(String tonoRequest, Producto prod) {
        if (tonoRequest != null && !tonoRequest.isBlank()) {
            return tonoRequest;
        }
        return prod.getPaletaTonos().isEmpty() ? "Universal" : prod.getPaletaTonos().get(0).getNombreTono();
    }

    static String hexEfectivo(String hexRequest, Producto prod) {
        if (hexRequest != null && !hexRequest.isBlank()) {
            return hexRequest;
        }
        return prod.getPaletaTonos().isEmpty() ? "#E8B4A0" : prod.getPaletaTonos().get(0).getHex();
    }
}
