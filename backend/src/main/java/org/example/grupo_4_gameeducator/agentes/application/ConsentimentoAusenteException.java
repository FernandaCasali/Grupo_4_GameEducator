package org.example.grupo_4_gameeducator.agentes.application;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** O colaborador nao autorizou o agente: HTTP 403. */
@ResponseStatus(HttpStatus.FORBIDDEN)
public class ConsentimentoAusenteException extends RuntimeException {

    public ConsentimentoAusenteException(Long alunoId) {
        super("Colaborador " + alunoId + " nao autorizou o acompanhamento pelo agente de IA");
    }
}
