package org.example.grupo_4_gameeducator.agentes.application;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Chamada a uma ferramenta sem o token do agente (ou com token errado): HTTP 401. */
@ResponseStatus(HttpStatus.UNAUTHORIZED)
public class TokenAgenteInvalidoException extends RuntimeException {

    public TokenAgenteInvalidoException() {
        super("Token do agente ausente ou invalido");
    }
}
