package org.example.grupo_4_gameeducator.agentes.application;

/** PORTA: o colaborador autoriza (ou revoga) o acompanhamento pelo agente de IA (RF04). */
public interface ConsentimentoRepositorio {

    void definir(Long alunoId, boolean permitido);

    boolean permitido(Long alunoId);
}
