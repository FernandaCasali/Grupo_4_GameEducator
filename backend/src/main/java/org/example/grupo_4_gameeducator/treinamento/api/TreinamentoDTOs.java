package org.example.grupo_4_gameeducator.treinamento.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.example.grupo_4_gameeducator.treinamento.application.Treinamento;

public class TreinamentoDTOs {

    private TreinamentoDTOs() {
        // so agrupa records; nao deve ser instanciada (JaCoCo ignora construtor privado vazio)
    }

    /** seed opcional: sem ela, usa 42 (treino reproduzivel). */
    public record SolicitarTreinamentoRequest(@Min(0) @Max(100000) Integer seed) {}

    public record TreinamentoResponse(
            String id,
            String status,
            int seed,
            String solicitadoEm,
            String finalizadoEm,
            String versaoModelo,
            Double acuracia,
            Double f1Macro,
            String mensagem
    ) {
        public static TreinamentoResponse de(Treinamento t) {
            return new TreinamentoResponse(t.id(), t.status().name(), t.seed(),
                    String.valueOf(t.solicitadoEm()),
                    t.finalizadoEm() == null ? null : t.finalizadoEm().toString(),
                    t.versaoModelo(), t.acuracia(), t.f1Macro(), t.mensagem());
        }
    }
}
