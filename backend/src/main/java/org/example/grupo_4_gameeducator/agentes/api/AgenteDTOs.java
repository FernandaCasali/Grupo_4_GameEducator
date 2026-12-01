package org.example.grupo_4_gameeducator.agentes.api;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public class AgenteDTOs {

    private AgenteDTOs() {
        // so agrupa records; nao deve ser instanciada (JaCoCo ignora construtor privado vazio)
    }

    public record ConsentimentoRequest(@NotNull(message = "permitido e obrigatorio") Boolean permitido) {}

    public record ConsentimentoResponse(Long alunoId, boolean permitido) {}

    public record OrientacaoRequest(
            @NotBlank(message = "objetivo e obrigatorio") @Size(max = 500) String objetivo,
            @NotNull @DecimalMin("0.0") @DecimalMax("10.0") Double notaAvaliacao
    ) {}

    public record OrientacaoResponse(Long alunoId, String plano, List<String> passos, boolean degradado) {}

    /** O que o agente pode ver do colaborador: so o necessario para orientar. */
    public record ContextoAgenteResponse(Long alunoId, String nome, int totalCursos, int cursosDesbloqueados, int saldoMoedas) {}
}
