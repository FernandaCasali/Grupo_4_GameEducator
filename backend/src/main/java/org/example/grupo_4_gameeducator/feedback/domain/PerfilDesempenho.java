package org.example.grupo_4_gameeducator.feedback.domain;

/**
 * AF / Spring AI - dados de desempenho do colaborador usados no feedback.
 * Java puro, sem Spring: monta o prompt do LLM e, se o LLM estiver fora, o feedback por regra (modo degradado).
 */
public record PerfilDesempenho(String nome, String nivel, int totalCursos, int cursosDesbloqueados, int saldoMoedas) {

    public static final String NIVEL_AVANCADO = "AVANCADO";
    public static final String NIVEL_INTERMEDIARIO = "INTERMEDIARIO";

    /** Pedido ao LLM: curto (ate 5 frases), em portugues, so com os dados informados. */
    public String prompt() {
        return "Voce e o mentor de carreira da plataforma GameEducator. Escreva um feedback curto, "
                + "com no maximo 5 frases, em portugues, para o colaborador abaixo. Cite pontos fortes e "
                + "proximos passos. Use SOMENTE os dados informados.\n\n"
                + "Nome: " + nome + "\n"
                + "Nivel de competencia: " + nivel + "\n"
                + "Cursos concluidos: " + totalCursos + "\n"
                + "Cursos bonus desbloqueados: " + cursosDesbloqueados + "\n"
                + "Saldo de moedas: " + saldoMoedas;
    }

    /** Fallback de dominio: 3 frases montadas por regra quando o LLM nao responde. */
    public String feedbackPorRegra() {
        String pontosFortes = totalCursos > 0
                ? nome + ", voce ja concluiu " + totalCursos + " curso(s) e acumulou " + saldoMoedas + " moedas."
                : nome + ", voce esta no inicio da sua trilha de formacao.";
        return pontosFortes + " " + proximoPasso() + " " + bonus();
    }

    private String proximoPasso() {
        if (NIVEL_AVANCADO.equals(nivel)) {
            return "Seu nivel e avancado: escolha um curso de especializacao e compartilhe o que sabe com o time.";
        }
        if (NIVEL_INTERMEDIARIO.equals(nivel)) {
            return "Seu nivel e intermediario: aprofunde a trilha atual para chegar ao avancado.";
        }
        return "Seu nivel e iniciante: conclua os cursos basicos da trilha antes de avancar.";
    }

    private String bonus() {
        return cursosDesbloqueados > 0
                ? "Aproveite os " + cursosDesbloqueados + " curso(s) bonus ja desbloqueados."
                : "Conclua mais cursos para desbloquear cursos bonus.";
    }
}
