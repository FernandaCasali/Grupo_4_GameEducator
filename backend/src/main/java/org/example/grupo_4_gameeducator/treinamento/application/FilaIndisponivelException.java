package org.example.grupo_4_gameeducator.treinamento.application;

public class FilaIndisponivelException extends RuntimeException {

    public FilaIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
