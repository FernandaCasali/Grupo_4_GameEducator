package org.example.grupo_4_gameeducator.treinamento.application;

/** Mensagem que o ml-worker devolve na fila ml.treinamento.concluido. */
public record ResultadoTreinamento(
        String jobId,
        String status,
        String versaoModelo,
        Double acuracia,
        Double f1Macro,
        String mensagem
) {}
