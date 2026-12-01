package org.example.grupo_4_gameeducator.agentes.application;

import java.util.List;

/**
 * PORTA para o agente de orientacao que roda no ia-service. O agente coordena as tarefas chamando
 * as ferramentas do Core (/api/agente/**). Deve lancar AgenteIndisponivelException se nao responder.
 */
public interface AgenteIaPort {

    ResultadoOrientacao orientar(Long alunoId, String objetivo, double notaAvaliacao);

    record ResultadoOrientacao(String plano, List<String> passos, boolean degradado) {}
}
