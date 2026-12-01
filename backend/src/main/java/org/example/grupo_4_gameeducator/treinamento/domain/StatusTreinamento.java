package org.example.grupo_4_gameeducator.treinamento.domain;

/** AF / RF05 - estados de uma solicitacao de treinamento do modelo de ML. */
public enum StatusTreinamento {
    /** Aceita pelo Core e publicada na fila; aguardando o ml-worker (pode estar fora do ar - RNF02). */
    PENDENTE,
    CONCLUIDO,
    FALHOU
}
