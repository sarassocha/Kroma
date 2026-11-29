package com.kroma.ecommerce;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:kroma_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class MvcIntegracionTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void vistaClienteCargaCatalogoYFiltrosSkinFirst() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("KROMA")))
                .andExpect(content().string(containsString("Base Sérum Skin-First Luminous")));

        mockMvc.perform(get("/api/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true))
                .andExpect(jsonPath("$.total").value(greaterThanOrEqualTo(10)));

        mockMvc.perform(get("/api/productos?categoria=Labios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(greaterThanOrEqualTo(2)));
    }

    @Test
    void toneMatcherApiCalculaDiagnostico() throws Exception {
        String payload = """
                {
                  "colorVenas": "azuladas",
                  "reaccionSol": "se_quema",
                  "joyeria": "plateada",
                  "tipoPiel": "Seca"
                }
                """;
        mockMvc.perform(post("/api/tone-matcher")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true))
                .andExpect(jsonPath("$.diagnostico.subtono").value("Frío"))
                .andExpect(jsonPath("$.recomendaciones", not(empty())));
    }

    @Test
    void seguridadAdminYCrudCompletoConHistorial() throws Exception {

        mockMvc.perform(get("/admin/api/pedidos"))
                .andExpect(status().isForbidden());

        MvcResult loginClienteRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"camila@ejemplo.com.co\",\"password\":\"Cliente123!\"}"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession clienteSession = (MockHttpSession) loginClienteRes.getRequest().getSession(false);

        mockMvc.perform(get("/admin/api/pedidos").session(clienteSession))
                .andExpect(status().isForbidden());

        MvcResult loginAdminRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"admin@kroma.com.co\",\"password\":\"KromaAdmin2026!\",\"modoAdmin\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.rol").value("admin"))
                .andReturn();
        MockHttpSession adminSession = (MockHttpSession) loginAdminRes.getRequest().getSession(false);

        mockMvc.perform(get("/tone-matcher")).andExpect(status().isOk());
        mockMvc.perform(get("/checkout")).andExpect(status().isOk());
        mockMvc.perform(get("/auth/login")).andExpect(status().isOk());
        mockMvc.perform(get("/auth/admin-login")).andExpect(status().isOk());
        mockMvc.perform(get("/mis-pedidos").session(clienteSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("KRM-104820")));
        mockMvc.perform(get("/admin").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Gestión de Catálogo y Ventas Kroma")));

        mockMvc.perform(get("/admin/api/pedidos").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(greaterThanOrEqualTo(1)));

        String nuevoProducto = """
                {
                  "codigo": "KRM-TEST-JAVA",
                  "nombre": "Iluminador Líquido Sol Colombiano",
                  "descripcionCorta": "Brillo sutil hidratante sin glitter grueso.",
                  "descripcionIngredientes": "Escualano vegetal, Vitamina E, Mica ética no abrasiva. Cruelty-Free.",
                  "categoria": "Rostro",
                  "precio": 41000,
                  "stock": 25,
                  "gamaTono": "Cálido",
                  "tipoPiel": ["Seca", "Mixta"],
                  "paletaTonos": "Champagne|#F4DFC8|Cálido"
                }
                """;
        MvcResult creadoRes = mockMvc.perform(post("/admin/api/productos")
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nuevoProducto))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.producto.nombre").value("Iluminador Líquido Sol Colombiano"))
                .andReturn();

        JsonNode creadoJson = objectMapper.readTree(creadoRes.getResponse().getContentAsString());
        String prodId = creadoJson.path("producto").path("id").asText();

        mockMvc.perform(put("/admin/api/productos/" + prodId)
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"precio\": 45900, \"stock\": 30}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.producto.precio").value(45900))
                .andExpect(jsonPath("$.producto.stock").value(30));

        mockMvc.perform(delete("/admin/api/productos/" + prodId).session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true));
    }
}
