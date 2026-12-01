package org.example.grupo_4_gameeducator.agentes.application;

import java.time.Instant;
import java.util.List;

/** PORTA: todo acesso do agente a uma ferramenta fica registrado, permitido ou negado (RNF03). */
public interface AuditoriaRepositorio {

    void registrar(RegistroAuditoria registro);

    List<RegistroAuditoria> listar(Long alunoId);

    record RegistroAuditoria(Long alunoId, String ferramenta, boolean permitido, String motivo, Instant em) {}
}
