package org.example.grupo_4_gameeducator.feedback.api;

public class FeedbackDTOs {

    private FeedbackDTOs() {
        // so agrupa records; nao deve ser instanciada (JaCoCo ignora construtor privado vazio)
    }

    /**
     * degradado=true: o LLM estava fora (sem chave, erro ou timeout) e o texto veio da regra de dominio.
     * origem: SPRING_AI quando o LLM respondeu; FALLBACK_REGRA no modo degradado (modelo nulo).
     */
    public record FeedbackResponse(
            Long alunoId,
            String nivel,
            String feedback,
            boolean degradado,
            String origem,
            String modelo
    ) {}
}
