package com.tucasaca.tienda;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import jakarta.servlet.http.Cookie;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:casaca-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class CasacaIntegrationTest {

    private static final String LOGIN_BODY =
            "{\"email\":\"ana.gomez@tucasaca.com\",\"password\":\"usuario123\"}";

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    /** Hace login y devuelve la cookie de sesión para reusar en los endpoints protegidos. */
    private Cookie loginYObtenerCookie() throws Exception {
        Cookie cookie = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(LOGIN_BODY))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("access_token");
        assertNotNull(cookie, "el login debería setear la cookie access_token");
        return cookie;
    }

    @Test
    void getCasacas_devuelve200YLista() throws Exception {
        mockMvc.perform(get("/api/casacas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").exists());
    }

    @Test
    void getCasacaPorId_inexistente_devuelve404() throws Exception {
        mockMvc.perform(get("/api/casacas/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void crearCasaca_sinAutenticacion_esRechazado() throws Exception {
        String body = "{\"equipoId\":1,\"ligaId\":1,\"talle\":\"M\",\"precio\":100.00}";
        int statusCode = mockMvc.perform(post("/api/casacas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andReturn().getResponse().getStatus();
        assertTrue(statusCode == 401 || statusCode == 403,
                "espera 401/403 y fue " + statusCode);
    }

    @Test
    void crearCasaca_bodyInvalido_devuelve400() throws Exception {
        String bodyInvalido = "{\"equipoId\":1,\"ligaId\":1,\"precio\":0}";
        mockMvc.perform(post("/api/casacas")
                        .cookie(loginYObtenerCookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyInvalido))
                .andExpect(status().isBadRequest());
    }

    @Test
    void crearCasaca_autenticadoYValido_devuelve201() throws Exception {
        String bodyValido = "{\"equipoId\":1,\"ligaId\":1,\"anio\":2024,\"jugador\":\"Insua\","
                + "\"numero\":16,\"talle\":\"M\",\"precio\":120.50,\"stock\":3}";
        mockMvc.perform(post("/api/casacas")
                        .cookie(loginYObtenerCookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyValido))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.talle").value("M"));
    }
}
