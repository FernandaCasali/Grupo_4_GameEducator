package org.example.grupo_4_gameeducator.feedback.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PerfilDesempenhoTest {

    @Test
    void promptLevaOsDadosDoColaboradorEALimiteDeFrases() {
        String prompt = new PerfilDesempenho("Duda", "AVANCADO", 12, 2, 300).prompt();

        assertTrue(prompt.contains("no maximo 5 frases"));
        assertTrue(prompt.contains("Nome: Duda"));
        assertTrue(prompt.contains("Nivel de competencia: AVANCADO"));
        assertTrue(prompt.contains("Cursos concluidos: 12"));
        assertTrue(prompt.contains("Cursos bonus desbloqueados: 2"));
        assertTrue(prompt.contains("Saldo de moedas: 300"));
    }

    @Test
    void regraParaAvancadoComCursosEBonus() {
        String texto = new PerfilDesempenho("Duda", "AVANCADO", 12, 2, 300).feedbackPorRegra();

        assertEquals("Duda, voce ja concluiu 12 curso(s) e acumulou 300 moedas. "
                + "Seu nivel e avancado: escolha um curso de especializacao e compartilhe o que sabe com o time. "
                + "Aproveite os 2 curso(s) bonus ja desbloqueados.", texto);
    }

    @Test
    void regraParaIntermediario() {
        String texto = new PerfilDesempenho("Ana", "INTERMEDIARIO", 5, 0, 50).feedbackPorRegra();

        assertTrue(texto.contains("Seu nivel e intermediario"));
        assertTrue(texto.endsWith("Conclua mais cursos para desbloquear cursos bonus."));
    }

    @Test
    void regraParaInicianteSemCursos() {
        String texto = new PerfilDesempenho("Bia", "INICIANTE", 0, 0, 0).feedbackPorRegra();

        assertTrue(texto.startsWith("Bia, voce esta no inicio da sua trilha de formacao."));
        assertTrue(texto.contains("Seu nivel e iniciante"));
    }
}
