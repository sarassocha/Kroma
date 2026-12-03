package com.kroma.ecommerce.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Controlador explicito para /error que reemplaza la Whitelabel Error Page de Spring Boot.
 */
@Controller
public class CustomErrorController extends BaseController implements ErrorController {

    @RequestMapping(value = "/error", produces = MediaType.TEXT_HTML_VALUE)
    public String manejarErrorHtml(HttpServletRequest request, HttpServletResponse response, Model model) {
        int status = obtenerCodigoEstado(request);
        response.setStatus(status);

        String rutaSolicitada = obtenerAtributoTexto(request, RequestDispatcher.ERROR_REQUEST_URI);
        String tituloError = switch (status) {
            case 404 -> "Página no encontrada";
            case 403 -> "Acceso restringido";
            case 400 -> "Solicitud inválida";
            default -> "Ocurrió un error inesperado";
        };
        String mensajeError = switch (status) {
            case 404 -> "La ruta que buscas no existe o fue movida dentro de Kroma Cosmetics.";
            case 403 -> "No tienes permisos para acceder a esta sección.";
            case 400 -> "No pudimos procesar la solicitud enviada.";
            default -> "Tuvimos un inconveniente al procesar tu solicitud. Intenta volver al catálogo.";
        };

        model.addAttribute("titulo", status + " | " + tituloError + " - Kroma Cosmetics");
        model.addAttribute("statusCode", status);
        model.addAttribute("tituloError", tituloError);
        model.addAttribute("mensajeError", mensajeError);
        model.addAttribute("rutaSolicitada", rutaSolicitada);
        return "error";
    }

    @RequestMapping("/error")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> manejarErrorJson(HttpServletRequest request) {
        int status = obtenerCodigoEstado(request);
        HttpStatus httpStatus = HttpStatus.resolve(status);
        String mensaje = status == 404
                ? "Recurso o ruta no encontrada."
                : (httpStatus != null ? httpStatus.getReasonPhrase() : "Error inesperado.");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", false);
        body.put("status", status);
        body.put("mensaje", mensaje);
        return ResponseEntity.status(status).body(body);
    }

    @GetMapping("/favicon.ico")
    @ResponseBody
    public ResponseEntity<Void> favicon() {
        return ResponseEntity.noContent().build();
    }

    private int obtenerCodigoEstado(HttpServletRequest request) {
        Object statusObj = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        if (statusObj instanceof Integer code && code >= 100 && code <= 599) {
            return code;
        }
        if (statusObj != null) {
            try {
                int code = Integer.parseInt(statusObj.toString());
                if (code >= 100 && code <= 599) {
                    return code;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return HttpStatus.INTERNAL_SERVER_ERROR.value();
    }

    private String obtenerAtributoTexto(HttpServletRequest request, String atributo) {
        Object valor = request.getAttribute(atributo);
        return valor != null ? valor.toString() : "";
    }
}
