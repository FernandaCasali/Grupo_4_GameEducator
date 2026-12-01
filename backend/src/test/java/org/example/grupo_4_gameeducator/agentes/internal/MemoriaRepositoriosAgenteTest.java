package org.example.grupo_4_gameeducator.agentes.internal;

import org.example.grupo_4_gameeducator.agentes.application.AuditoriaRepositorio.RegistroAuditoria;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class MemoriaRepositoriosAgenteTest {

    @Test
    void semRegistroNaoHaConsentimento() {
        var repo = new MemoriaConsentimentoRepositorio();
        assertFalse(repo.permitido(1L));

        repo.definir(1L, true);
        assertTrue(repo.permitido(1L));
        assertFalse(repo.permitido(2L));
    }

    @Test
    void auditoriaFiltraPorColaborador() {
        var repo = new MemoriaAuditoriaRepositorio();
        repo.registrar(new RegistroAuditoria(1L, "contexto", true, "ok", Instant.EPOCH));
        repo.registrar(new RegistroAuditoria(2L, "contexto", false, "token invalido", Instant.EPOCH));

        assertEquals(1, repo.listar(1L).size());
        assertEquals("token invalido", repo.listar(2L).get(0).motivo());
        assertTrue(repo.listar(3L).isEmpty());
    }
}
