package org.example.grupo_4_gameeducator.recomendacao.api;

import org.example.grupo_4_gameeducator.recomendacao.api.RecomendacaoDTOs.FonteResponse;
import org.example.grupo_4_gameeducator.recomendacao.api.RecomendacaoDTOs.RecomendacaoRagResponse;
import org.example.grupo_4_gameeducator.recomendacao.application.RecomendacaoRagAppService;
import org.example.grupo_4_gameeducator.shared.web.ApiExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class RecomendacaoRagControllerTest {

    @Mock
    private RecomendacaoRagAppService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new RecomendacaoRagController(service))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void repassaOsInteresses() throws Exception {
        when(service.recomendar(1L, "dados")).thenReturn(new RecomendacaoRagResponse(1L, "Trilha Dados",
                List.of(new FonteResponse("catalogo-de-trilhas.md", "Dados...", 0.5)), false, "RAG", "gemini"));

        mockMvc.perform(get("/api/alunos/1/recomendacoes-rag").param("interesses", "dados"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.texto").value("Trilha Dados"))
                .andExpect(jsonPath("$.fontes[0].documento").value("catalogo-de-trilhas.md"))
                .andExpect(jsonPath("$.origem").value("RAG"));
    }

    @Test
    void semInteressesUsaOPadrao() throws Exception {
        when(service.recomendar(1L, "minha proxima trilha")).thenReturn(
                new RecomendacaoRagResponse(1L, "x", List.of(), true, "FALLBACK_REGRA", null));

        mockMvc.perform(get("/api/alunos/1/recomendacoes-rag"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.degradado").value(true));
    }

    @Test
    void alunoInexistenteDa400() throws Exception {
        when(service.recomendar(99L, "minha proxima trilha")).thenThrow(new IllegalArgumentException("Aluno nao encontrado: 99"));

        mockMvc.perform(get("/api/alunos/99/recomendacoes-rag"))
                .andExpect(status().isBadRequest());
    }
}
