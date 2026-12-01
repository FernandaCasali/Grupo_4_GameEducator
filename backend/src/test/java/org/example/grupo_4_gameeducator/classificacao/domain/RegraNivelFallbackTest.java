package org.example.grupo_4_gameeducator.classificacao.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RegraNivelFallbackTest {

    @Test
    void notaAltaEMuitosCursosEhAvancado() {
        assertEquals(NivelCompetencia.AVANCADO, RegraNivelFallback.estimar(10, 8.0));
    }

    @Test
    void notaAltaComPoucosCursosEhIntermediario() {
        assertEquals(NivelCompetencia.INTERMEDIARIO, RegraNivelFallback.estimar(2, 9.0));
    }

    @Test
    void notaMediaEhIntermediario() {
        assertEquals(NivelCompetencia.INTERMEDIARIO, RegraNivelFallback.estimar(0, 5.0));
    }

    @Test
    void notaBaixaMasComCursosEhIntermediario() {
        assertEquals(NivelCompetencia.INTERMEDIARIO, RegraNivelFallback.estimar(5, 2.0));
    }

    @Test
    void notaBaixaESemCursosEhIniciante() {
        assertEquals(NivelCompetencia.INICIANTE, RegraNivelFallback.estimar(1, 3.0));
    }
}
