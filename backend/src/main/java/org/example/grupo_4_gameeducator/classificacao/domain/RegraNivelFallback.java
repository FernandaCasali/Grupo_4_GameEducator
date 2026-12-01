package org.example.grupo_4_gameeducator.classificacao.domain;

/**
 * Regra de dominio usada SOMENTE quando o modelo de ML esta indisponivel (modo degradado).
 * Java puro, sem Spring: e uma estimativa grosseira, nao substitui o modelo.
 */
public final class RegraNivelFallback {

    private RegraNivelFallback() {
    }

    public static NivelCompetencia estimar(int totalCursos, double notaAvaliacao) {
        if (notaAvaliacao >= 8 && totalCursos >= 10) {
            return NivelCompetencia.AVANCADO;
        }
        if (notaAvaliacao >= 5 || totalCursos >= 5) {
            return NivelCompetencia.INTERMEDIARIO;
        }
        return NivelCompetencia.INICIANTE;
    }
}
