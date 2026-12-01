package org.example.grupo_4_gameeducator.treinamento.application;

import org.example.grupo_4_gameeducator.treinamento.domain.StatusTreinamento;
import org.example.grupo_4_gameeducator.treinamento.internal.MemoriaTreinamentoRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** RF05 + RNF02: o treino e aceito na hora e o status evolui quando o ml-worker responde. */
class TreinamentoAppServiceTest {

    private static final Instant AGORA = Instant.parse("2026-11-27T12:00:00Z");

    private final Clock relogio = Clock.fixed(AGORA, ZoneOffset.UTC);
    private final List<String> publicados = new ArrayList<>();
    private TreinamentoRepositorio repositorio;
    private TreinamentoAppService service;

    @BeforeEach
    void setUp() {
        repositorio = new MemoriaTreinamentoRepositorio();
        service = new TreinamentoAppService(repositorio, (jobId, seed) -> publicados.add(jobId + ":" + seed), relogio);
    }

    @Test
    void solicitarRegistraPendenteEPublicaNaFila() {
        Treinamento t = service.solicitar(7);

        assertEquals(StatusTreinamento.PENDENTE, t.status());
        assertEquals(7, t.seed());
        assertEquals(AGORA, t.solicitadoEm());
        assertNull(t.finalizadoEm());
        assertEquals(List.of(t.id() + ":7"), publicados);
        assertEquals(t, service.consultar(t.id()));
    }

    @Test
    void brokerForaDoArViraFalhouComOMotivo() {
        FilaTreinamentoPort filaFora = (jobId, seed) -> {
            throw new FilaIndisponivelException("connection refused", null);
        };
        service = new TreinamentoAppService(repositorio, filaFora, relogio);

        Treinamento t = service.solicitar(42);

        assertEquals(StatusTreinamento.FALHOU, t.status());
        assertTrue(t.mensagem().contains("connection refused"));
        assertEquals(StatusTreinamento.FALHOU, service.consultar(t.id()).status());
    }

    @Test
    void resultadoConcluidoAtualizaMetricasEVersao() {
        Treinamento t = service.solicitar(42);

        service.registrarResultado(new ResultadoTreinamento(t.id(), "CONCLUIDO", "logreg-1", 0.93, 0.92, null));

        Treinamento atual = service.consultar(t.id());
        assertEquals(StatusTreinamento.CONCLUIDO, atual.status());
        assertEquals("logreg-1", atual.versaoModelo());
        assertEquals(0.93, atual.acuracia());
        assertEquals(0.92, atual.f1Macro());
        assertEquals(AGORA, atual.finalizadoEm());
    }

    @Test
    void resultadoComFalhaGuardaAMensagem() {
        Treinamento t = service.solicitar(42);

        service.registrarResultado(new ResultadoTreinamento(t.id(), "FALHOU", null, null, null, "csv invalido"));

        Treinamento atual = service.consultar(t.id());
        assertEquals(StatusTreinamento.FALHOU, atual.status());
        assertEquals("csv invalido", atual.mensagem());
    }

    @Test
    void resultadoSemJobIdOuDesconhecidoEhIgnorado() {
        Treinamento t = service.solicitar(42);

        service.registrarResultado(new ResultadoTreinamento(null, "CONCLUIDO", "x", 1.0, 1.0, "sem id"));
        service.registrarResultado(new ResultadoTreinamento("nao-existe", "CONCLUIDO", "x", 1.0, 1.0, null));

        assertEquals(StatusTreinamento.PENDENTE, service.consultar(t.id()).status());
        assertEquals(1, service.listar().size());
    }

    @Test
    void consultarInexistenteLancaErro() {
        assertThrows(IllegalArgumentException.class, () -> service.consultar("nao-existe"));
    }
}
