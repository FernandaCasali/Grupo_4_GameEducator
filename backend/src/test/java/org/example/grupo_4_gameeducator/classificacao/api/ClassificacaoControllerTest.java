package org.example.grupo_4_gameeducator.classificacao.api;

import org.example.grupo_4_gameeducator.classificacao.api.ClassificacaoDTOs.CompetenciaResponse;
import org.example.grupo_4_gameeducator.classificacao.application.ClassificacaoAppService;
import org.example.grupo_4_gameeducator.shared.web.ApiExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Map;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ClassificacaoControllerTest {

    @Mock
    private ClassificacaoAppService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ClassificacaoController(service))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void deveClassificarOAluno() throws Exception {
        when(service.classificar(1L, 7.5)).thenReturn(new CompetenciaResponse(
                1L, "INTERMEDIARIO", Map.of("INTERMEDIARIO", 0.8), "logreg-x", false, "ML"));

        mockMvc.perform(post("/api/alunos/1/competencia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notaAvaliacao\":7.5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nivel").value("INTERMEDIARIO"))
                .andExpect(jsonPath("$.origem").value("ML"))
                .andExpect(jsonPath("$.degradado").value(false));
    }

    @Test
    void deveRejeitarNotaForaDe0A10SemChamarOServico() throws Exception {
        mockMvc.perform(post("/api/alunos/1/competencia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notaAvaliacao\":11}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void deveDevolver400ParaAlunoInexistente() throws Exception {
        when(service.classificar(99L, 5.0)).thenThrow(new IllegalArgumentException("Aluno nao encontrado: 99"));

        mockMvc.perform(post("/api/alunos/99/competencia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notaAvaliacao\":5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("Aluno nao encontrado: 99"));
    }
}
