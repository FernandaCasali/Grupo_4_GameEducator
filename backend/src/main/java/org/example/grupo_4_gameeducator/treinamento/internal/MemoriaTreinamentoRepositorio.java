package org.example.grupo_4_gameeducator.treinamento.internal;

import org.example.grupo_4_gameeducator.treinamento.application.Treinamento;
import org.example.grupo_4_gameeducator.treinamento.application.TreinamentoRepositorio;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ADAPTER em memoria (PoC). Trade-off registrado no ADR: o historico de status se perde se o Core
 * reiniciar (a mensagem na fila nao se perde). Em producao: tabela no PostgreSQL atras da mesma porta.
 */
@Component
public class MemoriaTreinamentoRepositorio implements TreinamentoRepositorio {

    private final Map<String, Treinamento> dados = new ConcurrentHashMap<>();

    @Override
    public Treinamento salvar(Treinamento treinamento) {
        dados.put(treinamento.id(), treinamento);
        return treinamento;
    }

    @Override
    public Optional<Treinamento> buscar(String id) {
        return Optional.ofNullable(dados.get(id));
    }

    @Override
    public List<Treinamento> listar() {
        return dados.values().stream()
                .sorted(Comparator.comparing(Treinamento::solicitadoEm).reversed())
                .toList();
    }
}
