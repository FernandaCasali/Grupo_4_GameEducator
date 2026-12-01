package org.example.grupo_4_gameeducator.treinamento.internal;

import org.example.grupo_4_gameeducator.treinamento.application.Treinamento;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class MemoriaTreinamentoRepositorioTest {

    @Test
    void listaDoMaisRecenteParaOMaisAntigo() {
        var repo = new MemoriaTreinamentoRepositorio();
        repo.salvar(Treinamento.novo("a", 1, Instant.parse("2026-01-01T00:00:00Z")));
        repo.salvar(Treinamento.novo("b", 2, Instant.parse("2026-02-01T00:00:00Z")));

        assertEquals("b", repo.listar().get(0).id());
        assertEquals("a", repo.listar().get(1).id());
        assertTrue(repo.buscar("a").isPresent());
        assertTrue(repo.buscar("z").isEmpty());
    }
}
