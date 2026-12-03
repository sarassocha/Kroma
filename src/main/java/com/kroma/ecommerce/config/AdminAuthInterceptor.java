package com.kroma.ecommerce.config;

import java.io.IOException;
import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Component
public class AdminAuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (esUsuarioAdministrador(request)) {
            return true;
        }

        if (esRutaDeApiAdmin(request)) {
            responderAccesoDenegadoJson(response);
            return false;
        }

        redirigirALoginDeAdmin(response);
        return false;
    }

    private boolean esUsuarioAdministrador(HttpServletRequest request) {
        HttpSession sesion = request.getSession(false);
        if (sesion == null) {
            return false;
        }

        Object usuarioActual = sesion.getAttribute("usuarioActual");
        if (!(usuarioActual instanceof Map<?, ?> datosUsuario)) {
            return false;
        }

        Object rol = datosUsuario.get("rol");
        return "admin".equals(rol);
    }

    private boolean esRutaDeApiAdmin(HttpServletRequest request) {
        String ruta = request.getRequestURI();
        return ruta.startsWith("/admin/api/");
    }

    private void responderAccesoDenegadoJson(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN); // 403 Prohibido
        response.setContentType("application/json;charset=UTF-8");

        String mensajeJson = """
                {
                  "ok": false,
                  "mensaje": "Acceso restringido. Se requieren credenciales especiales de Administrador."
                }
                """;
        response.getWriter().write(mensajeJson);
    }

    private void redirigirALoginDeAdmin(HttpServletResponse response) throws IOException {
        response.sendRedirect("/auth/admin-login?error=acceso_restringido");
    }
}