package org.example.grupo_4_gameeducator.feedback.application;

import io.micrometer.core.instrument.Metrics;
import org.example.grupo_4_gameeducator.aluno.api.AlunoDTOs.AlunoResponse;
import org.example.grupo_4_gameeducator.aluno.api.AlunoGateway;
import org.example.grupo_4_gameeducator.classificacao.application.ClassificacaoAppService;
import org.example.grupo_4_gameeducator.feedback.api.FeedbackDTOs.FeedbackResponse;
import org.example.grupo_4_gameeducator.feedback.domain.PerfilDesempenho;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * AF / Spring AI - feedback personalizado de desempenho.
 * Monta o perfil (dados do aluno + nivel de competencia da classificacao) e pede o texto ao LLM pela PORTA.
 * Chamada SINCRONA com timeout no adapter; LLM fora -> feedback por regra (degradado), o Core segue no ar.
 */
@Service
public class FeedbackAppService {

    public static final String ORIGEM_SPRING_AI = "SPRING_AI";
    public static final String ORIGEM_FALLBACK = "FALLBACK_REGRA";

    private static final Logger log = LoggerFactory.getLogger(FeedbackAppService.class);

    private final AlunoGateway alunos;
    private final ClassificacaoAppService classificacao;
    private final GeradorTextoPort gerador;

    public FeedbackAppService(AlunoGateway alunos, ClassificacaoAppService classificacao, GeradorTextoPort gerador) {
        this.alunos = alunos;
        this.classificacao = classificacao;
        this.gerador = gerador;
    }

    public FeedbackResponse gerar(Long alunoId, double nota) {
        // escrito assim (e nao "nota < 0 || nota > 10") para tambem rejeitar NaN
        if (!(nota >= 0 && nota <= 10)) {
            throw new IllegalArgumentException("nota deve estar entre 0 e 10");
        }
        AlunoResponse aluno = alunos.buscarPorId(alunoId);
        String nivel = classificacao.classificar(alunoId, nota).nivel();
        PerfilDesempenho perfil = new PerfilDesempenho(aluno.nome(), nivel, aluno.totalCursos(),
                aluno.cursosDesbloqueados().size(), aluno.saldoMoedas());
        try {
            String texto = gerador.gerar(perfil.prompt());
            Metrics.counter("gameeducator.feedbacks", "origem", ORIGEM_SPRING_AI).increment();
            return new FeedbackResponse(alunoId, nivel, texto, false, ORIGEM_SPRING_AI, gerador.modelo());
        } catch (GeradorTextoIndisponivelException ex) {
            log.warn("LLM indisponivel; feedback por regra (modo degradado): {}", ex.getMessage());
            Metrics.counter("gameeducator.feedbacks", "origem", ORIGEM_FALLBACK).increment();
            return new FeedbackResponse(alunoId, nivel, perfil.feedbackPorRegra(), true, ORIGEM_FALLBACK, null);
        }
    }
}
