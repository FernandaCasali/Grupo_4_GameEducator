package org.example.grupo_4_gameeducator.agentes.application;

public class AgenteIndisponivelException extends RuntimeException {

    public AgenteIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
