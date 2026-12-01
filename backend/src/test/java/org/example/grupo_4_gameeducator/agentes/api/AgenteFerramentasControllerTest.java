package org.example.grupo_4_gameeducator.agentes.api;

import org.example.grupo_4_gameeducator.agentes.api.AgenteDTOs.ContextoAgenteResponse;
import org.example.grupo_4_gameeducator.agentes.application.AgenteAppService;
import org.example.grupo_4_gameeducator.agentes.application.ConsentimentoAusenteException;
import org.example.grupo_4_gameeducator.agentes.application.TokenAgenteInvalidoException;
import org.example.grupo_4_gameeducator.classificacao.api.ClassificacaoDTOs.CompetenciaResponse;
import org.example.grupo_4_gameeducator.classificacao.application.ClassificacaoAppService;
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
import java.util.Map;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AgenteFerramentasControllerTest {

    private static final String H = AgenteFerramentasController.HEADER_TOKEN;

    @Mock
    private AgenteAppService agentes;
    @Mock
    private ClassificacaoAppService classificacao;
    @Mock
    private RecomendacaoRagAppService recomendacao;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AgenteFerramentasController(agentes, classificacao, recomendacao))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void contextoComTokenEConsentimento() throws Exception {
        when(agentes.contexto(1L)).thenReturn(new ContextoAgenteResponse(1L, "Carolina", 10, 2, 300));

        mockMvc.perform(get("/api/agente/alunos/1/contexto").header(H, "t"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Carolina"))
                .andExpect(jsonPath("$.cursosDesbloqueados").value(2));

        verify(agentes).autorizarFerramenta("t", 1L, "contexto");
    }

    @Test
    void semTokenDa401ENaoLeDados() throws Exception {
        doThrow(new TokenAgenteInvalidoException()).when(agentes).autorizarFerramenta(null, 1L, "contexto");

        mockMvc.perform(get("/api/agente/alunos/1/contexto"))
                .andExpect(status().isUnauthorized());

        verify(agentes, never()).contexto(1L);
    }

    @Test
    void competenciaUsaOModuloDeClassificacao() throws Exception {
        when(classificacao.classificar(1L, 8.0)).thenReturn(
                new CompetenciaResponse(1L, "AVANCADO", Map.of("AVANCADO", 0.9), "logreg-1", false, "ML"));

        mockMvc.perform(get("/api/agente/alunos/1/competencia").header(H, "t").param("nota", "8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nivel").value("AVANCADO"));
    }

    @Test
    void recomendacoesSemConsentimentoDa403() throws Exception {
        doThrow(new ConsentimentoAusenteException(1L)).when(agentes).autorizarFerramenta("t", 1L, "recomendacoes");

        mockMvc.perform(get("/api/agente/alunos/1/recomendacoes").header(H, "t").param("interesses", "dados"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(recomendacao);
    }

    @Test
    void recomendacoesUsaORag() throws Exception {
        when(recomendacao.recomendar(1L, "dados")).thenReturn(
                new RecomendacaoRagResponse(1L, "Trilha Dados", List.of(), false, "RAG", "gemini"));

        mockMvc.perform(get("/api/agente/alunos/1/recomendacoes").header(H, "t").param("interesses", "dados"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.texto").value("Trilha Dados"));
    }
}
