package org.example.grupo_4_gameeducator.feedback.application;

/** O LLM nao pode responder (sem chave, erro, timeout, resposta vazia). O servico degrada para a regra. */
public class GeradorTextoIndisponivelException extends RuntimeException {

    public GeradorTextoIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
