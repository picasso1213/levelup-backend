package com.levelup.backend.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UsuarioBoletaIntegracionTest {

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

    private String bearer(String correo) throws Exception {
        return "Bearer " + token(correo);
    }

    @Test
    void miPerfilSinTokenDevuelve401() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void clienteNoPuedeEliminarNiCambiarRoles() throws Exception {
        String cliente = bearer("cliente@gmail.com");
        mockMvc.perform(delete("/api/v1/usuarios/1").header("Authorization", cliente))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/usuarios/1/rol")
                        .header("Authorization", cliente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rol\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void canjeSinIdDevuelve400() throws Exception {
        mockMvc.perform(post("/api/v1/usuarios/me/canjes")
                        .header("Authorization", bearer("cliente@gmail.com"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idCanje\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminListaLosUsuariosSembrados() throws Exception {
        mockMvc.perform(get("/api/v1/usuarios").header("Authorization", bearer("admin@levelup.cl")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void misComprasDeUnClienteNuevoEstaVacia() throws Exception {
        mockMvc.perform(get("/api/v1/boletas/mis-compras")
                        .header("Authorization", bearer("cliente@gmail.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void clienteNoPuedeListarTodasLasBoletas() throws Exception {
        mockMvc.perform(get("/api/v1/boletas").header("Authorization", bearer("cliente@gmail.com")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminYVendedorListanTodasLasBoletas() throws Exception {
        mockMvc.perform(get("/api/v1/boletas").header("Authorization", bearer("admin@levelup.cl")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/boletas").header("Authorization", bearer("vendedor@levelup.cl")))
                .andExpect(status().isOk());
    }

    @Test
    void boletaInexistenteDevuelve404() throws Exception {
        mockMvc.perform(get("/api/v1/boletas/99999").header("Authorization", bearer("admin@levelup.cl")))
                .andExpect(status().isNotFound());
    }

    @Test
    void categoriaPorIdYCategoriaInexistente() throws Exception {
        mockMvc.perform(get("/api/v1/categorias/1")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/categorias/99999")).andExpect(status().isNotFound());
    }
}