package com.kroma.ecommerce.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;

import org.springframework.stereotype.Service;

import com.kroma.ecommerce.exception.RecursoNoEncontradoException;
import com.kroma.ecommerce.exception.ReglaNegocioException;
import com.kroma.ecommerce.model.DetallePedido;
import com.kroma.ecommerce.model.ItemCarrito;
import com.kroma.ecommerce.model.Pedido;
import com.kroma.ecommerce.model.Producto;
import com.kroma.ecommerce.model.repository.PedidoRepository;
import com.kroma.ecommerce.model.repository.ProductoRepository;

/**
 * Nucleo del checkout: arma el pedido, lo valida y descuenta stock.
 *
 * Antes todo esto estaba dentro del metodo confirmarPedido de PedidoController
 * (que recibia 13 parametros). Ahora el controlador recibe el formulario y
 * delega aqui; las reglas de negocio y la concurrencia viven en este servicio.
 */
@Service
public class PedidoService {

    private final ProductoRepository productoRepo;
    private final PedidoRepository pedidoRepo;

    /**
     * Protege el descuento de stock.
     * Es correcto para una sola instancia; con varias instancias habria que
     * pasar a bloqueo optimista (@Version) o SELECT ... FOR UPDATE.
     */
    private final ReentrantLock stockLock = new ReentrantLock(true);

    public PedidoService(ProductoRepository productoRepo, PedidoRepository pedidoRepo) {
        this.productoRepo = productoRepo;
        this.pedidoRepo = pedidoRepo;
    }

    /**
     * Confirma un pedido a partir de la bolsa de compras.
     *
     * Orden deliberado: primero se valida el pedido y solo despues se toca el
     * inventario, de modo que un rechazo (Ley 1480, empaque) no descuente stock.
     */
    public Pedido confirmar(List<ItemCarrito> carrito, DatosCheckout datos, String clienteIdSesion) {
        if (carrito.isEmpty()) {
            throw new ReglaNegocioException("Tu bolsa de compras esta vacia.");
        }

        Pedido pedido = armarPedido(carrito, datos, clienteIdSesion);
        pedido.validar();

        descontarStock(carrito);

        Pedido guardado = pedidoRepo.save(pedido);
        carrito.clear();
        return guardado;
    }

    /** Construye el pedido en memoria sin persistir ni tocar stock. */
    private Pedido armarPedido(List<ItemCarrito> carrito, DatosCheckout datos, String clienteIdSesion) {
        List<DetallePedido> detalles = new ArrayList<>();
        for (ItemCarrito item : carrito) {
            Producto prod = productoRepo.findById(item.getProductoId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "El producto " + item.getNombreProducto() + " ya no existe."));
            detalles.add(new DetallePedido(prod.getId(), prod.getCodigo(), prod.getNombre(),
                    item.getTonoSeleccionado(), item.getHexTono(), item.getCantidad(), prod.getPrecio()));
        }

        Pedido pedido = new Pedido();
        if (clienteIdSesion != null) {
            pedido.setClienteId(clienteIdSesion);
        }
        pedido.setDatosCliente(new Pedido.DatosCliente(
                datos.nombre(), datos.cedula(), datos.correo(), datos.telefono()));
        pedido.setDireccionEntrega(new Pedido.DireccionEntrega(
                datos.direccion(), datos.ciudad(), datos.departamento(), datos.notas()));
        pedido.setItems(detalles);
        pedido.setMetodoPago(datos.metodoPago());
        pedido.setTipoEmpaqueSostenible(datos.tipoEmpaqueSostenible());
        pedido.setAceptoLey1480(datos.aceptoLey1480());
        return pedido;
    }

    /** Descuenta stock bajo lock. Solo se llama despues de validar el pedido. */
    private void descontarStock(List<ItemCarrito> carrito) {
        stockLock.lock();
        try {
            for (ItemCarrito item : carrito) {
                Producto prod = productoRepo.findById(item.getProductoId())
                        .orElseThrow(() -> new RecursoNoEncontradoException(
                                "El producto " + item.getNombreProducto() + " ya no existe."));
                prod.descontarStock(item.getCantidad());
                productoRepo.save(prod);
            }
        } finally {
            stockLock.unlock();
        }
    }

    /** Pedidos de un cliente autenticado: por id o por correo del pedido. */
    public List<Pedido> pedidosDeCliente(String clienteId, String correo) {
        return pedidoRepo.findByClienteIdOrDatosClienteCorreoIgnoreCaseOrderByFechaPedidoDesc(clienteId, correo);
    }

    /** Pedidos consultados solo por correo (invitado o consulta puntual). */
    public List<Pedido> pedidosPorCorreo(String correo) {
        return pedidoRepo.findByDatosClienteCorreoIgnoreCaseOrderByFechaPedidoDesc(correo);
    }

    public List<Pedido> todos() {
        return pedidoRepo.findAllByOrderByFechaPedidoDesc();
    }

    public Optional<Pedido> buscar(String id) {
        return pedidoRepo.findById(id);
    }

    public long ingresosTotales() {
        return todos().stream().mapToLong(Pedido::getTotal).sum();
    }

    /** Cambia el estado del pedido y, si pasa a Entregado, fija la fecha de entrega real. */
    public Pedido cambiarEstado(String pedidoId, String nuevoEstado) {
        Pedido pedido = pedidoRepo.findById(pedidoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido no encontrado."));
        pedido.setEstadoPedido(nuevoEstado);
        if ("Entregado".equals(nuevoEstado)) {
            pedido.setFechaEntregaReal(GarantiaService.ahora());
        }
        return pedidoRepo.save(pedido);
    }

    /**
     * Datos del formulario de checkout.
     * Reemplaza los 10 parametros sueltos que antes recibia el controlador.
     */
    public record DatosCheckout(
            String nombre,
            String cedula,
            String correo,
            String telefono,
            String direccion,
            String ciudad,
            String departamento,
            String notas,
            String metodoPago,
            String tipoEmpaqueSostenible,
            boolean aceptoLey1480
    ) {
    }
}
