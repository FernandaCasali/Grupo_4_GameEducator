package org.example.grupo_4_gameeducator.classificacao.application;

public class ClassificadorIndisponivelException extends RuntimeException {

    public ClassificadorIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
