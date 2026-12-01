package org.example.grupo_4_gameeducator.treinamento.application;

import java.util.List;
import java.util.Optional;

/** PORTA de persistencia do status dos treinamentos. */
public interface TreinamentoRepositorio {

    Treinamento salvar(Treinamento treinamento);

    Optional<Treinamento> buscar(String id);

    List<Treinamento> listar();
}
