package org.example.grupo_4_gameeducator.agentes.internal;

import org.example.grupo_4_gameeducator.agentes.application.ConsentimentoRepositorio;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** ADAPTER em memoria (PoC). Padrao: sem registro = sem consentimento (privacidade por padrao). */
@Component
public class MemoriaConsentimentoRepositorio implements ConsentimentoRepositorio {

    private final Map<Long, Boolean> dados = new ConcurrentHashMap<>();

    @Override
    public void definir(Long alunoId, boolean permitido) {
        dados.put(alunoId, permitido);
    }

    @Override
    public boolean permitido(Long alunoId) {
        return dados.getOrDefault(alunoId, false);
    }
}
