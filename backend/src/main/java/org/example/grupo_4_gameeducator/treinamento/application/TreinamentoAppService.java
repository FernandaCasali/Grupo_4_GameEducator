package org.example.grupo_4_gameeducator.treinamento.application;

import io.micrometer.core.instrument.Metrics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

/**
 * AF / RF05 + RNF02 - treinamento ASSINCRONO do modelo de ML.
 *
 * solicitar(): registra PENDENTE, publica na fila e responde na hora (HTTP 202). Quem publica e o
 * proprio Core: se o ml-worker estiver fora, a mensagem espera na fila duravel e a solicitacao
 * continua sendo aceita (RNF02). Se o proprio broker estiver fora, a solicitacao vira FALHOU com o motivo.
 * registrarResultado(): chamado quando o ml-worker publica o resultado em ml.treinamento.concluido.
 */
@Service
public class TreinamentoAppService {

    static final String CONCLUIDO = "CONCLUIDO";

    private static final Logger log = LoggerFactory.getLogger(TreinamentoAppService.class);

    private final TreinamentoRepositorio repositorio;
    private final FilaTreinamentoPort fila;
    private final Clock relogio;

    public TreinamentoAppService(TreinamentoRepositorio repositorio, FilaTreinamentoPort fila, Clock relogio) {
        this.repositorio = repositorio;
        this.fila = fila;
        this.relogio = relogio;
    }

    public Treinamento solicitar(int seed) {
        Treinamento treinamento = repositorio.salvar(
                Treinamento.novo(UUID.randomUUID().toString(), seed, relogio.instant()));
        try {
            fila.publicar(treinamento.id(), seed);
            Metrics.counter("gameeducator.treinamentos.solicitados").increment();
            return treinamento;
        } catch (FilaIndisponivelException ex) {
            log.warn("Fila de treinamento indisponivel: {}", ex.getMessage());
            return repositorio.salvar(treinamento.falhou("Fila indisponivel: " + ex.getMessage(), relogio.instant()));
        }
    }

    public void registrarResultado(ResultadoTreinamento resultado) {
        if (resultado.jobId() == null) {
            log.warn("Resultado de treinamento sem jobId ignorado: {}", resultado.mensagem());
            return;
        }
        repositorio.buscar(resultado.jobId()).ifPresentOrElse(
                atual -> repositorio.salvar(CONCLUIDO.equals(resultado.status())
                        ? atual.concluido(resultado.versaoModelo(), resultado.acuracia(), resultado.f1Macro(), relogio.instant())
                        : atual.falhou(resultado.mensagem(), relogio.instant())),
                () -> log.warn("Resultado de treinamento desconhecido ignorado: {}", resultado.jobId()));
        Metrics.counter("gameeducator.treinamentos.finalizados", "status", String.valueOf(resultado.status())).increment();
    }

    public Treinamento consultar(String id) {
        return repositorio.buscar(id)
                .orElseThrow(() -> new IllegalArgumentException("Treinamento nao encontrado: " + id));
    }

    public List<Treinamento> listar() {
        return repositorio.listar();
    }
}
