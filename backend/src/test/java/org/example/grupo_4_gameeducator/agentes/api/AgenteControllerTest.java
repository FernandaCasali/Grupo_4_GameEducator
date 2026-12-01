package org.example.grupo_4_gameeducator.agentes.api;

import org.example.grupo_4_gameeducator.agentes.api.AgenteDTOs.OrientacaoResponse;
import org.example.grupo_4_gameeducator.agentes.application.AgenteAppService;
import org.example.grupo_4_gameeducator.agentes.application.AuditoriaRepositorio.RegistroAuditoria;
import org.example.grupo_4_gameeducator.agentes.application.ConsentimentoAusenteException;
import org.example.grupo_4_gameeducator.shared.web.ApiExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AgenteControllerTest {

    @Mock
    private AgenteAppService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AgenteController(service))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void registraOConsentimento() throws Exception {
        when(service.definirConsentimento(1L, true)).thenReturn(true);

        mockMvc.perform(put("/api/alunos/1/consentimento-agente")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"permitido\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.permitido").value(true));
    }

    @Test
    void consentimentoSemCampoDa400() throws Exception {
        mockMvc.perform(put("/api/alunos/1/consentimento-agente")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void devolveAOrientacao() throws Exception {
        when(service.orientar(1L, "backend", 7.0)).thenReturn(new OrientacaoResponse(1L, "Plano", List.of("a: b"), false));

        mockMvc.perform(post("/api/alunos/1/orientacao")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"objetivo\":\"backend\",\"notaAvaliacao\":7}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plano").value("Plano"))
                .andExpect(jsonPath("$.passos[0]").value("a: b"));
    }

    @Test
    void orientacaoSemConsentimentoDa403() throws Exception {
        when(service.orientar(1L, "backend", 7.0)).thenThrow(new ConsentimentoAusenteException(1L));

        mockMvc.perform(post("/api/alunos/1/orientacao")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"objetivo\":\"backend\",\"notaAvaliacao\":7}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void orientacaoComObjetivoVazioDa400() throws Exception {
        mockMvc.perform(post("/api/alunos/1/orientacao")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"objetivo\":\" \",\"notaAvaliacao\":7}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void listaAAuditoria() throws Exception {
        when(service.auditoria(1L)).thenReturn(List.of(
                new RegistroAuditoria(1L, "contexto", false, "token invalido", Instant.EPOCH)));

        mockMvc.perform(get("/api/alunos/1/auditoria-agente"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ferramenta").value("contexto"))
                .andExpect(jsonPath("$[0].permitido").value(false));
    }
}
