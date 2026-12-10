package com.levelup.backend.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegracionTest {

    private static final String CLAVE = "Level2026!";

    @Autowired
    private MockMvc mockMvc;

    private String token(String correo) throws Exception {
        String cuerpo = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + correo + "\",\"password\":\"" + CLAVE + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(cuerpo, "$.token");
    }

    @Test
    void productoPorIdEsPublico() throws Exception {
        mockMvc.perform(get("/api/v1/productos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre", notNullValue()));
    }

    @Test
    void productoInexistenteDevuelve404() throws Exception {
        mockMvc.perform(get("/api/v1/productos/99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void categoriasSonPublicas() throws Exception {
        mockMvc.perform(get("/api/v1/categorias"))
                .andExpect(status().isOk());
    }

    @Test
    void adminCreaYElimina​UnProducto() throws Exception {
        String admin = token("admin@levelup.cl");
        String nuevo = "{\"nombre\":\"Teclado Prueba\",\"descripcion\":\"Mecánico\",\"precio\":30000,"
                + "\"stock\":5,\"imagen\":\"/images/teclado.jpg\",\"categoriaId\":1}";

        String respuesta = mockMvc.perform(post("/api/v1/productos")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nuevo))
                .andExpect(status().is2xxSuccessful())
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(respuesta, "$.id");

        // Se borra en el mismo test para no alterar el conteo de productos de otros tests
        mockMvc.perform(delete("/api/v1/productos/" + id)
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().is2xxSuccessful());
    }

    @Test
    void clienteVeSuPropioPerfil() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios/me")
                        .header("Authorization", "Bearer " + token("cliente@gmail.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("cliente@gmail.com"))
                .andExpect(jsonPath("$.rol").value("CLIENTE"));
    }

    @Test
    void registroConCorreoRepetidoDevuelve409() throws Exception {
        String cuerpo = "{\"nombre\":\"Otro\",\"apellidos\":\"Usuario\",\"run\":\"7.654.321-6\","
                + "\"correo\":\"cliente@gmail.com\",\"password\":\"1234\",\"fechaNacimiento\":\"2000-05-10\","
                + "\"region\":\"Región Metropolitana de Santiago\",\"comuna\":\"Santiago\","
                + "\"direccion\":\"Calle Falsa 123\"}";
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isConflict());
    }

    @Test
    void registroInvalidoDevuelve400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"\",\"correo\":\"no-es-correo\"}"))
                .andExpect(status().isBadRequest());
    }
}