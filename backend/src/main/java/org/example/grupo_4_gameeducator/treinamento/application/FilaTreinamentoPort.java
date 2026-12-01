package org.example.grupo_4_gameeducator.treinamento.application;

/**
 * PORTA para a fila de treinamento (RabbitMQ no adapter). O Core so PUBLICA o pedido e segue em frente:
 * quem treina e o ml-worker, em outro processo, no seu proprio tempo.
 * Deve lancar FilaIndisponivelException se o broker nao aceitar a mensagem.
 */
public interface FilaTreinamentoPort {

    void publicar(String jobId, int seed);
}
