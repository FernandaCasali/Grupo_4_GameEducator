package org.example.grupo_4_gameeducator.feedback.application;

/**
 * PORTA de saida para o LLM. O application so conhece esta interface; o adapter com Spring AI fica em internal.
 * Trocar de provedor (Gemini, OpenAI, modelo local) = trocar so o adapter.
 */
public interface GeradorTextoPort {

    /**
     * Gera o texto para o prompt.
     *
     * @throws GeradorTextoIndisponivelException sem chave, erro, timeout ou resposta vazia do LLM
     */
    String gerar(String prompt);

    /** Nome do modelo usado (vai na resposta para rastreabilidade). */
    String modelo();
}
