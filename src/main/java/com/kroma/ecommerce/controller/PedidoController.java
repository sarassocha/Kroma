package com.kroma.ecommerce.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.kroma.ecommerce.dto.CarritoActualizarRequest;
import com.kroma.ecommerce.dto.CarritoRequest;
import com.kroma.ecommerce.dto.CheckoutForm;
import com.kroma.ecommerce.service.CarritoService;
import com.kroma.ecommerce.service.GarantiaService;
import com.kroma.ecommerce.service.PedidoService;
import com.kroma.ecommerce.model.GarantiaTono;
import com.kroma.ecommerce.model.ItemCarrito;
import com.kroma.ecommerce.model.Pedido;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

@Controller
public class PedidoController extends BaseController {

    private static final List<String> DEPARTAMENTOS_CO = List.of(
            "Cundinamarca", "Antioquia", "Valle del Cauca", "Atlántico",
            "Santander", "Bolívar", "Risaralda", "Caldas", "Boyacá", "Tolima", "Nariño", "Meta"
    );

    private final CarritoService carritoService;
    private final PedidoService pedidoService;
    private final GarantiaService garantiaService;

    public PedidoController(CarritoService carritoService,
                            PedidoService pedidoService,
                            GarantiaService garantiaService) {
        this.carritoService = carritoService;
        this.pedidoService = pedidoService;
        this.garantiaService = garantiaService;
    }

    @GetMapping("/api/carrito")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> verCarrito(HttpSession session) {
        return ok(carritoService.resumen(obtenerCarrito(session)));
    }

    @PostMapping("/api/carrito/agregar")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> agregarAlCarrito(@Valid @RequestBody CarritoRequest body,
                                                                HttpSession session) {
        return ok(carritoService.agregar(obtenerCarrito(session), body.productoId(), body.cantidad(),
                body.tonoSeleccionado(), body.hexTono()));
    }

    @PutMapping("/api/carrito/actualizar")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> actualizarCantidad(@Valid @RequestBody CarritoActualizarRequest body,
                                                                  HttpSession session) {
        List<ItemCarrito> carrito = obtenerCarrito(session);
        carritoService.actualizarCantidad(carrito, body.productoId(), body.tonoSeleccionado(), body.cantidad());
        return ok(carritoService.resumen(carrito));
    }

    @DeleteMapping("/api/carrito/eliminar")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> eliminarDelCarrito(@RequestBody Map<String, Object> body,
                                                                  HttpSession session) {
        String productoId = String.valueOf(body.getOrDefault("productoId", ""));
        String tono = String.valueOf(body.getOrDefault("tonoSeleccionado", ""));
        List<ItemCarrito> carrito = obtenerCarrito(session);
        carritoService.eliminar(carrito, productoId, tono);
        return ok(carritoService.resumen(carrito));
    }

    @GetMapping("/api/envio/cotizar")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> cotizarEnvio(@RequestParam(defaultValue = "Cundinamarca") String departamento,
                                                            HttpSession session) {
        long subtotal = subtotalCarrito(obtenerCarrito(session));
        long envio = Pedido.calcularCostoEnvio(departamento, subtotal);
        return ok(Map.of("departamento", departamento, "subtotal", subtotal, "costoEnvio", envio, "total", subtotal + envio));
    }

    @GetMapping("/checkout")
    public String mostrarCheckout(HttpSession session, Model model) {
        List<ItemCarrito> carrito = obtenerCarrito(session);
        long subtotal = subtotalCarrito(carrito);
        model.addAttribute("titulo", "Finalizar Compra Sostenible | Kroma Cosmetics");
        model.addAttribute("itemsCarrito", carrito);
        model.addAttribute("subtotal", subtotal);
        model.addAttribute("costoEnvioInicial", Pedido.calcularCostoEnvio("Cundinamarca", subtotal));
        model.addAttribute("departamentos", DEPARTAMENTOS_CO);
        model.addAttribute("pedidoConfirmado", null);
        model.addAttribute("error", null);
        return "client/checkout";
    }

    @PostMapping("/checkout")
    public String confirmarPedido(@ModelAttribute CheckoutForm form,
                                  HttpSession session,
                                  Model model) {
        List<ItemCarrito> carrito = obtenerCarrito(session);
        try {
            Map<String, Object> actual = usuarioActual(session);
            String clienteId = actual != null ? String.valueOf(actual.get("id")) : null;

            Pedido guardado = pedidoService.confirmar(carrito, form.aDatos(), clienteId);
            session.setAttribute("ultimoCorreoPedido", guardado.getDatosCliente().getCorreo());

            model.addAttribute("titulo", "Compra Confirmada | Kroma Cosmetics");
            model.addAttribute("itemsCarrito", List.of());
            model.addAttribute("subtotal", 0L);
            model.addAttribute("costoEnvioInicial", 0L);
            model.addAttribute("departamentos", DEPARTAMENTOS_CO);
            model.addAttribute("pedidoConfirmado", guardado);
            model.addAttribute("error", null);
            return "client/checkout";
        } catch (RuntimeException e) {
            long subtotal = carritoService.subtotal(carrito);
            model.addAttribute("titulo", "Finalizar Compra Sostenible | Kroma Cosmetics");
            model.addAttribute("itemsCarrito", carrito);
            model.addAttribute("subtotal", subtotal);
            model.addAttribute("costoEnvioInicial", Pedido.calcularCostoEnvio("Cundinamarca", subtotal));
            model.addAttribute("departamentos", DEPARTAMENTOS_CO);
            model.addAttribute("pedidoConfirmado", null);
            model.addAttribute("error", e.getMessage());
            return "client/checkout";
        }
    }

    @GetMapping("/mis-pedidos")
    public String mostrarMisPedidos(@RequestParam(required = false) String correo,
                                    HttpSession session,
                                    Model model) {
        Map<String, Object> actual = usuarioActual(session);
        String correoConsulta = correo != null ? correo.trim().toLowerCase()
                : (actual != null ? String.valueOf(actual.get("correo"))
                : String.valueOf(session.getAttribute("ultimoCorreoPedido") != null
                        ? session.getAttribute("ultimoCorreoPedido") : ""));

        List<Pedido> pedidos = List.of();
        List<GarantiaTono> garantias = List.of();

        if (actual != null && "cliente".equals(actual.get("rol"))) {
            String uid = String.valueOf(actual.get("id"));
            String ucorreo = String.valueOf(actual.get("correo"));
            pedidos = pedidoService.pedidosDeCliente(uid, ucorreo);
            garantias = garantiaService.solicitudesDeCliente(uid, ucorreo);
        } else if (!correoConsulta.isBlank()) {
            pedidos = pedidoService.pedidosPorCorreo(correoConsulta);
            garantias = garantiaService.solicitudesPorCorreo(correoConsulta);
        }

        model.addAttribute("titulo", "Mis Pedidos y Garantía de Tono | Kroma Cosmetics");
        model.addAttribute("pedidos", pedidos);
        model.addAttribute("garantias", garantias);
        model.addAttribute("correoConsulta", correoConsulta);
        return "client/mis-pedidos";
    }

    @PostMapping("/api/garantias")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> solicitarGarantia(@RequestBody Map<String, String> body,
                                                                 HttpSession session) {
        Map<String, Object> actual = usuarioActual(session);
        String clienteId = actual != null ? String.valueOf(actual.get("id")) : null;

        GarantiaTono guardada = garantiaService.radicar(
                body.get("pedidoId"), clienteId,
                body.get("productoNombre"), body.get("tonoOriginal"),
                body.get("tonoSolicitado"), body.get("motivo"));

        return ResponseEntity.status(201).body(Map.of(
                "ok", true,
                "mensaje", "Solicitud " + guardada.getCodigoSolicitud() + " radicada dentro del plazo de 7 días.",
                "garantia", guardada
        ));
    }

    private long subtotalCarrito(List<ItemCarrito> carrito) {
        return carritoService.subtotal(carrito);
    }
}
