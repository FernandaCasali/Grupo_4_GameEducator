package org.example.grupo_4_gameeducator.feedback.api;

import org.example.grupo_4_gameeducator.feedback.api.FeedbackDTOs.FeedbackResponse;
import org.example.grupo_4_gameeducator.feedback.application.FeedbackAppService;
import org.example.grupo_4_gameeducator.shared.web.ApiExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class FeedbackControllerTest {

    @Mock
    private FeedbackAppService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new FeedbackController(service))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void deveDevolverOFeedbackComTodosOsCampos() throws Exception {
        when(service.gerar(1L, 7.5)).thenReturn(new FeedbackResponse(
                1L, "INTERMEDIARIO", "Bom ritmo.", false, "SPRING_AI", "gemini-3.8-flash"));

        mockMvc.perform(get("/api/alunos/1/feedback-ia").param("nota", "7.5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alunoId").value(1))
                .andExpect(jsonPath("$.nivel").value("INTERMEDIARIO"))
                .andExpect(jsonPath("$.feedback").value("Bom ritmo."))
                .andExpect(jsonPath("$.degradado").value(false))
                .andExpect(jsonPath("$.origem").value("SPRING_AI"))
                .andExpect(jsonPath("$.modelo").value("gemini-3.8-flash"));
    }

    @Test
    void semNotaOuNotaNaoNumericaDa400SemChamarOServico() throws Exception {
        mockMvc.perform(get("/api/alunos/1/feedback-ia")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/alunos/1/feedback-ia").param("nota", "abc")).andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void notaInvalidaOuAlunoInexistenteDa400ComMensagem() throws Exception {
        when(service.gerar(1L, 11.0)).thenThrow(new IllegalArgumentException("nota deve estar entre 0 e 10"));

        mockMvc.perform(get("/api/alunos/1/feedback-ia").param("nota", "11"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("nota deve estar entre 0 e 10"));
    }
}
