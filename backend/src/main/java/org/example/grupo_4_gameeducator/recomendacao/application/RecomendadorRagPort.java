package org.example.grupo_4_gameeducator.recomendacao.application;

import java.util.List;

/**
 * PORTA para o RAG (AF / RF03): recuperacao nos documentos institucionais + geracao pelo LLM.
 * Deve lancar RecomendadorIndisponivelException quando o servico nao responde.
 */
public interface RecomendadorRagPort {

    RespostaRag recomendar(Long alunoId, String interesses, List<String> cursosDoAluno);

    record Fonte(String documento, String trecho, double score) {}

    /** degradado=true quando o ia-service respondeu sem LLM (so trechos). */
    record RespostaRag(String texto, List<Fonte> fontes, boolean degradado, String modelo) {}
}
