package com.kroma.ecommerce.service;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;

import com.kroma.ecommerce.exception.RecursoNoEncontradoException;
import com.kroma.ecommerce.model.GarantiaTono;
import com.kroma.ecommerce.model.Pedido;
import com.kroma.ecommerce.model.repository.GarantiaTonoRepository;
import com.kroma.ecommerce.model.repository.PedidoRepository;

/**
 * Reglas de la garantia de tono (RD06: 7 dias desde la entrega).
 *
 * Antes la validacion y el armado del objeto vivian en PedidoController.
 * Aqui la regla queda en un solo lugar y el controlador solo la invoca.
 */
@Service
public class GarantiaService {

    private final GarantiaTonoRepository garantiaRepo;
    private final PedidoRepository pedidoRepo;

    public GarantiaService(GarantiaTonoRepository garantiaRepo, PedidoRepository pedidoRepo) {
        this.garantiaRepo = garantiaRepo;
        this.pedidoRepo = pedidoRepo;
    }

    /**
     * Radica una solicitud de garantia sobre un pedido.
     * Lanza RecursoNoEncontrado si el pedido no existe y ReglaNegocio
     * (desde validar()) si esta fuera de plazo o le faltan datos.
     */
    public GarantiaTono radicar(String pedidoId, String clienteIdSesion,
                                String productoNombre, String tonoOriginal,
                                String tonoSolicitado, String motivo) {
        Pedido pedido = pedidoRepo.findById(pedidoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Pedido no encontrado."));

        GarantiaTono garantia = new GarantiaTono();
        garantia.setPedidoId(pedido.getId());
        garantia.setNumeroPedido(pedido.getNumeroPedido());
        garantia.setClienteId(clienteIdSesion != null ? clienteIdSesion : pedido.getClienteId());
        garantia.setCorreoCliente(pedido.getDatosCliente().getCorreo());
        garantia.setProductoNombre(productoNombre);
        garantia.setTonoOriginal(tonoOriginal);
        garantia.setTonoSolicitado(tonoSolicitado);
        garantia.setMotivo(motivo);
        garantia.setFechaEntregaPedido(pedido.getFechaEntregaReal() != null
                ? pedido.getFechaEntregaReal()
                : pedido.getFechaPedido());

        garantia.validar();
        return garantiaRepo.save(garantia);
    }

    /** Solicitudes de un cliente autenticado: por id o por correo. */
    public List<GarantiaTono> solicitudesDeCliente(String clienteId, String correo) {
        return garantiaRepo.findByClienteIdOrCorreoClienteIgnoreCaseOrderByFechaSolicitudDesc(clienteId, correo);
    }

    /** Solicitudes consultadas solo por correo. */
    public List<GarantiaTono> solicitudesPorCorreo(String correo) {
        return garantiaRepo.findByCorreoClienteIgnoreCaseOrderByFechaSolicitudDesc(correo);
    }

    public List<GarantiaTono> todas() {
        return garantiaRepo.findAllByOrderByFechaSolicitudDesc();
    }

    /** Cambia el estado de una solicitud (uso del panel de administracion). */
    public GarantiaTono cambiarEstado(String garantiaId, String nuevoEstado) {
        GarantiaTono g = garantiaRepo.findById(garantiaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Solicitud no encontrada."));
        g.setEstadoSolicitud(nuevoEstado);
        return garantiaRepo.save(g);
    }

    public long contarPendientes() {
        return garantiaRepo.findAllByOrderByFechaSolicitudDesc().stream()
                .filter(g -> "Pendiente".equals(g.getEstadoSolicitud()))
                .count();
    }

    /** Marca la entrega como cumplida; lo usa el cambio de estado del pedido. */
    public static Instant ahora() {
        return Instant.now();
    }
}
