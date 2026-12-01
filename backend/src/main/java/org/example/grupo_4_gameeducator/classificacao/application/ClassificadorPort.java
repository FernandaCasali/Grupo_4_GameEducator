package org.example.grupo_4_gameeducator.classificacao.application;

import java.util.Map;

/**
 * PORTA para o modelo de ML de classificacao (AF / RF02).
 * O Core nao sabe se a implementacao e HTTP, fila ou modelo local.
 * Deve lancar ClassificadorIndisponivelException quando o servico nao responde.
 */
public interface ClassificadorPort {

    Resultado classificar(Entrada entrada);

    record Entrada(Long alunoId, int totalCursos, int cursosDesbloqueados, int saldoMoedas, double notaAvaliacao) {}

    record Resultado(String nivel, Map<String, Double> probabilidades, String versaoModelo) {}
}
