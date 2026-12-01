package org.example.grupo_4_gameeducator.treinamento.application;

import org.example.grupo_4_gameeducator.treinamento.domain.StatusTreinamento;

import java.time.Instant;

/** Estado de uma solicitacao de treinamento (imutavel: cada mudanca gera uma nova instancia). */
public record Treinamento(
        String id,
        int seed,
        StatusTreinamento status,
        Instant solicitadoEm,
        Instant finalizadoEm,
        String versaoModelo,
        Double acuracia,
        Double f1Macro,
        String mensagem
) {

    public static Treinamento novo(String id, int seed, Instant agora) {
        return new Treinamento(id, seed, StatusTreinamento.PENDENTE, agora, null, null, null, null, null);
    }

    public Treinamento falhou(String motivo, Instant agora) {
        return new Treinamento(id, seed, StatusTreinamento.FALHOU, solicitadoEm, agora, null, null, null, motivo);
    }

    public Treinamento concluido(String versao, Double acuracia, Double f1Macro, Instant agora) {
        return new Treinamento(id, seed, StatusTreinamento.CONCLUIDO, solicitadoEm, agora, versao, acuracia, f1Macro, null);
    }
}
