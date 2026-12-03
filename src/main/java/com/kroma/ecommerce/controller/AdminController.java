package com.kroma.ecommerce.controller;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.kroma.ecommerce.dto.ProductoForm;
import com.kroma.ecommerce.model.GarantiaTono;
import com.kroma.ecommerce.model.Pedido;
import com.kroma.ecommerce.model.Producto;
import com.kroma.ecommerce.service.GarantiaService;
import com.kroma.ecommerce.service.PedidoService;
import com.kroma.ecommerce.service.ProductoService;

@Controller
@RequestMapping("/admin")
public class AdminController extends BaseController {

    private final ProductoService productoService;
    private final PedidoService pedidoService;
    private final GarantiaService garantiaService;

    public AdminController(ProductoService productoService,
                           PedidoService pedidoService,
                           GarantiaService garantiaService) {
        this.productoService = productoService;
        this.pedidoService = pedidoService;
        this.garantiaService = garantiaService;
    }

    @GetMapping
    public String mostrarDashboard(@RequestParam(required = false) String ok,
                                   @RequestParam(required = false) String error,
                                   Model model) {
        List<Producto> productos = productoService.todos();
        List<Pedido> pedidos = pedidoService.todos();
        List<GarantiaTono> garantias = garantiaService.todas();

        model.addAttribute("titulo", "Panel Administrativo | Kroma Cosmetics S.A.S.");
        model.addAttribute("productos", productos);
        model.addAttribute("pedidos", pedidos);
        model.addAttribute("garantias", garantias);
        model.addAttribute("totalProductos", productos.size());
        model.addAttribute("totalPedidos", pedidos.size());
        model.addAttribute("ingresosTotales", pedidoService.ingresosTotales());
        model.addAttribute("stockBajo", productoService.contarStockBajo(10));
        model.addAttribute("garantiasPendientes", garantiaService.contarPendientes());
        model.addAttribute("flashOk", ok);
        model.addAttribute("flashError", error);
        return "admin/dashboard";
    }

    @PostMapping("/productos")
    public String agregarProductoWeb(@ModelAttribute ProductoForm form) {
        try {
            Producto prod = productoService.crear(form.aCampos());
            return "redirect:/admin?ok=" + encode("Producto '" + prod.getNombre() + "' agregado al catálogo.");
        } catch (RuntimeException e) {
            return "redirect:/admin?error=" + encode(e.getMessage());
        }
    }

    @PostMapping("/productos/{id}/editar")
    public String editarProductoWeb(@PathVariable String id, @ModelAttribute ProductoForm form) {
        try {
            Producto prod = productoService.actualizar(id, form.aCampos());
            return "redirect:/admin?ok=" + encode("Especificaciones de '" + prod.getNombre() + "' actualizadas.");
        } catch (RuntimeException e) {
            return "redirect:/admin?error=" + encode(e.getMessage());
        }
    }

    @PostMapping("/productos/{id}/eliminar")
    public String eliminarProductoWeb(@PathVariable String id) {
        try {
            String nombre = productoService.eliminar(id);
            return "redirect:/admin?ok=" + encode("Producto '" + nombre + "' eliminado del catálogo.");
        } catch (RuntimeException e) {
            return "redirect:/admin?error=" + encode(e.getMessage());
        }
    }


    @GetMapping("/api/pedidos")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> listarHistorialComprasApi() {
        List<Pedido> pedidos = pedidoService.todos();
        return ok(Map.of("total", pedidos.size(), "pedidos", pedidos));
    }

    @PostMapping("/api/productos")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> agregarProductoApi(@RequestBody Map<String, Object> body) {
        Producto guardado = productoService.crearDesdeMapa(body);
        return ResponseEntity.status(201).body(Map.of(
                "ok", true,
                "mensaje", "Producto agregado correctamente.",
                "producto", guardado
        ));
    }

    @PutMapping("/api/productos/{id}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> editarProductoApi(@PathVariable String id,
                                                                 @RequestBody Map<String, Object> body) {
        Producto guardado = productoService.actualizarDesdeMapa(id, body);
        return ok(Map.of("mensaje", "Especificaciones actualizadas.", "producto", guardado));
    }

    @DeleteMapping("/api/productos/{id}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> eliminarProductoApi(@PathVariable String id) {
        String nombre = productoService.eliminar(id);
        return ok(Map.of("mensaje", "Producto '" + nombre + "' eliminado."));
    }

    @PatchMapping("/api/pedidos/{id}/estado")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> actualizarEstadoPedido(@PathVariable String id,
                                                                      @RequestBody Map<String, String> body) {
        Pedido pedido = pedidoService.cambiarEstado(id, body.get("estadoPedido"));
        return ok(Map.of("pedido", pedido));
    }

    @PatchMapping("/api/garantias/{id}/estado")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> actualizarEstadoGarantia(@PathVariable String id,
                                                                        @RequestBody Map<String, String> body) {
        GarantiaTono g = garantiaService.cambiarEstado(id, body.get("estadoSolicitud"));
        return ok(Map.of("garantia", g));
    }

    private String encode(String text) {
        return URLEncoder.encode(text != null ? text : "", StandardCharsets.UTF_8);
    }
}
