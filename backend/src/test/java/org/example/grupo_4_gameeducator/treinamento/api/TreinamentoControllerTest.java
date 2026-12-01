package org.example.grupo_4_gameeducator.treinamento.api;

import org.example.grupo_4_gameeducator.shared.web.ApiExceptionHandler;
import org.example.grupo_4_gameeducator.treinamento.application.Treinamento;
import org.example.grupo_4_gameeducator.treinamento.application.TreinamentoAppService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TreinamentoControllerTest {

    private static final Instant T0 = Instant.parse("2026-11-27T12:00:00Z");

    @Mock
    private TreinamentoAppService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TreinamentoController(service))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void semCorpoUsaSeedPadraoEResponde202() throws Exception {
        when(service.solicitar(TreinamentoController.SEED_PADRAO)).thenReturn(Treinamento.novo("j1", 42, T0));

        mockMvc.perform(post("/api/ml/treinamentos"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.id").value("j1"))
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.finalizadoEm").doesNotExist());
    }

    @Test
    void corpoSemSeedTambemUsaOPadrao() throws Exception {
        when(service.solicitar(42)).thenReturn(Treinamento.novo("j1", 42, T0));

        mockMvc.perform(post("/api/ml/treinamentos").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isAccepted());
    }

    @Test
    void usaASeedInformada() throws Exception {
        when(service.solicitar(7)).thenReturn(Treinamento.novo("j2", 7, T0));

        mockMvc.perform(post("/api/ml/treinamentos").contentType(MediaType.APPLICATION_JSON).content("{\"seed\":7}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.seed").value(7));
    }

    @Test
    void seedInvalidaDa400() throws Exception {
        mockMvc.perform(post("/api/ml/treinamentos").contentType(MediaType.APPLICATION_JSON).content("{\"seed\":-1}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void consultaOStatusDeUmTreino() throws Exception {
        Treinamento concluido = Treinamento.novo("j1", 42, T0).concluido("logreg-1", 0.9, 0.88, T0.plusSeconds(5));
        when(service.consultar("j1")).thenReturn(concluido);

        mockMvc.perform(get("/api/ml/treinamentos/j1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDO"))
                .andExpect(jsonPath("$.versaoModelo").value("logreg-1"))
                .andExpect(jsonPath("$.finalizadoEm").value("2026-11-27T12:00:05Z"));
    }

    @Test
    void treinoInexistenteDa400() throws Exception {
        when(service.consultar("x")).thenThrow(new IllegalArgumentException("Treinamento nao encontrado: x"));

        mockMvc.perform(get("/api/ml/treinamentos/x"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("Treinamento nao encontrado: x"));
    }

    @Test
    void listaOsTreinos() throws Exception {
        when(service.listar()).thenReturn(List.of(Treinamento.novo("j1", 42, T0)));

        mockMvc.perform(get("/api/ml/treinamentos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("j1"));
    }
}
