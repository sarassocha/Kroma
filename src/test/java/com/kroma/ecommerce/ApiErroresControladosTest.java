package com.kroma.ecommerce;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Pruebas de camino negativo sobre la capa HTTP (4.2).
 * Verifican que una entrada invalida produce un 400 controlado
 * (mensaje legible) y no un 500 con stacktrace.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:kroma_neg_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ApiErroresControladosTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Login sin correo ni contrasena responde 400, no 500")
    void loginVacioResponde400() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ok").value(false))
                .andExpect(jsonPath("$.mensaje").exists());
    }

    @Test
    @DisplayName("Login con correo malformado responde 400")
    void loginCorreoInvalidoResponde400() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"no-es-un-correo\",\"password\":\"Cliente123!\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ok").value(false));
    }

    @Test
    @DisplayName("Login con contrasena corta responde 400")
    void loginPasswordCortaResponde400() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"camila@ejemplo.com.co\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ok").value(false));
    }

    @Test
    @DisplayName("Credenciales incorrectas responde 401 (no 500)")
    void loginCredencialesIncorrectasResponde401() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"camila@ejemplo.com.co\",\"password\":\"ClaveIncorrecta999!\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.ok").value(false));
    }

    @Test
    @DisplayName("Agregar al carrito sin productoId responde 400")
    void carritoSinProductoResponde400() throws Exception {
        mockMvc.perform(post("/api/carrito/agregar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cantidad\":2}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ok").value(false));
    }

    @Test
    @DisplayName("Agregar al carrito con cantidad 0 responde 400 (@Min)")
    void carritoCantidadCeroResponde400() throws Exception {
        mockMvc.perform(post("/api/carrito/agregar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productoId\":\"cualquiera\",\"cantidad\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.ok").value(false));
    }

    @Test
    @DisplayName("Agregar un producto inexistente responde 404")
    void carritoProductoInexistenteResponde404() throws Exception {
        mockMvc.perform(post("/api/carrito/agregar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productoId\":\"no-existe\",\"cantidad\":1}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.ok").value(false));
    }

    @Test
    @DisplayName("Garantia sobre un pedido inexistente responde 404 (recurso ausente)")
    void garantiaPedidoInexistenteResponde404() throws Exception {
        mockMvc.perform(post("/api/garantias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pedidoId\":\"no-existe\",\"productoNombre\":\"X\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.ok").value(false));
    }

    @Test
    @DisplayName("Admin sin sesion responde 403 en la API")
    void adminSinSesionResponde403() throws Exception {
        mockMvc.perform(get("/admin/api/pedidos"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Cliente autenticado no puede entrar a la API de admin")
    void clienteNoAccedeApiAdmin() throws Exception {
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"camila@ejemplo.com.co\",\"password\":\"Cliente123!\"}"))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession sesionCliente = (MockHttpSession) login.getRequest().getSession(false);

        mockMvc.perform(get("/admin/api/pedidos").session(sesionCliente))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Health check de Actuator responde UP")
    void healthCheckRespondeUp() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
