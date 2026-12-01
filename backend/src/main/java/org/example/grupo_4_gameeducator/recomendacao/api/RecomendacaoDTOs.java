package org.example.grupo_4_gameeducator.recomendacao.api;

import java.util.List;

public class RecomendacaoDTOs {

    private RecomendacaoDTOs() {
        // so agrupa records; nao deve ser instanciada (JaCoCo ignora construtor privado vazio)
    }

    public record RecomendacaoItem(String curso, String motivo) {}

    /** degradado=true indica que a IA esta indisponivel e a lista veio vazia (comportamento degradado aceito). */
    public record RecomendacaoResponse(List<RecomendacaoItem> recomendacoes, boolean degradado, String origem) {}

    /** AF / RF03 - trecho de documento institucional usado como contexto pelo RAG. */
    public record FonteResponse(String documento, String trecho, double score) {}

    /**
     * Resposta do RAG. degradado=true: sem LLM (so trechos recuperados) ou IA fora (texto padrao, sem fontes).
     * origem: RAG quando o ia-service respondeu; FALLBACK_SEM_IA quando estava fora.
     */
    public record RecomendacaoRagResponse(
            Long alunoId,
            String texto,
            List<FonteResponse> fontes,
            boolean degradado,
            String origem,
            String modelo
    ) {}
}
