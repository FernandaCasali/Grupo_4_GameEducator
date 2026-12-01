package org.example.grupo_4_gameeducator.classificacao.api;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

public class ClassificacaoDTOs {

    private ClassificacaoDTOs() {
        // so agrupa records; nao deve ser instanciada (JaCoCo ignora construtor privado vazio)
    }

    /** Nota da avaliacao de competencias feita pelo colaborador (0 a 10). */
    public record ClassificarRequest(
            @NotNull(message = "notaAvaliacao e obrigatoria")
            @DecimalMin(value = "0.0", message = "notaAvaliacao minima e 0")
            @DecimalMax(value = "10.0", message = "notaAvaliacao maxima e 10")
            Double notaAvaliacao
    ) {}

    /** degradado=true: o ML estava fora e o nivel veio da regra de dominio (probabilidades vazias). */
    public record CompetenciaResponse(
            Long alunoId,
            String nivel,
            Map<String, Double> probabilidades,
            String versaoModelo,
            boolean degradado,
            String origem
    ) {}
}
