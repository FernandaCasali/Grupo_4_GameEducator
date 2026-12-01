package org.example.grupo_4_gameeducator.agentes.internal;

import org.example.grupo_4_gameeducator.agentes.application.AuditoriaRepositorio;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** ADAPTER em memoria (PoC). Em producao: tabela de auditoria so de insercao. */
@Component
public class MemoriaAuditoriaRepositorio implements AuditoriaRepositorio {

    private final List<RegistroAuditoria> registros = new CopyOnWriteArrayList<>();

    @Override
    public void registrar(RegistroAuditoria registro) {
        registros.add(registro);
    }

    @Override
    public List<RegistroAuditoria> listar(Long alunoId) {
        return registros.stream().filter(r -> alunoId.equals(r.alunoId())).toList();
    }
}
