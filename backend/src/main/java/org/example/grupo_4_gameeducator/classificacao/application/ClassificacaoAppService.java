package org.example.grupo_4_gameeducator.classificacao.application;

import io.micrometer.core.instrument.Metrics;
import org.example.grupo_4_gameeducator.aluno.api.AlunoDTOs.AlunoResponse;
import org.example.grupo_4_gameeducator.aluno.api.AlunoGateway;
import org.example.grupo_4_gameeducator.classificacao.api.ClassificacaoDTOs.CompetenciaResponse;
import org.example.grupo_4_gameeducator.classificacao.application.ClassificadorPort.Entrada;
import org.example.grupo_4_gameeducator.classificacao.application.ClassificadorPort.Resultado;
import org.example.grupo_4_gameeducator.classificacao.domain.RegraNivelFallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * AF / RF02 - classifica a competencia do colaborador com ML.
 * Chamada SINCRONA (o usuario espera a resposta), protegida por timeout no adapter.
 * Se o ML estiver fora, responde em modo degradado com a regra de dominio (RNF04: IA nao derruba o Core).
 */
@Service
public class ClassificacaoAppService {

    public static final String ORIGEM_ML = "ML";
    public static final String ORIGEM_FALLBACK = "FALLBACK_REGRA";

    private static final Logger log = LoggerFactory.getLogger(ClassificacaoAppService.class);

    private final AlunoGateway alunos;
    private final ClassificadorPort classificador;

    public ClassificacaoAppService(AlunoGateway alunos, ClassificadorPort classificador) {
        this.alunos = alunos;
        this.classificador = classificador;
    }

    public CompetenciaResponse classificar(Long alunoId, double notaAvaliacao) {
        AlunoResponse aluno = alunos.buscarPorId(alunoId);
        Entrada entrada = new Entrada(alunoId, aluno.totalCursos(), aluno.cursosDesbloqueados().size(),
                aluno.saldoMoedas(), notaAvaliacao);
        try {
            Resultado r = classificador.classificar(entrada);
            Metrics.counter("gameeducator.classificacoes", "origem", ORIGEM_ML).increment();
            return new CompetenciaResponse(alunoId, r.nivel(), r.probabilidades(), r.versaoModelo(), false, ORIGEM_ML);
        } catch (ClassificadorIndisponivelException ex) {
            log.warn("Modelo de ML indisponivel; classificando em modo degradado: {}", ex.getMessage());
            Metrics.counter("gameeducator.classificacoes", "origem", ORIGEM_FALLBACK).increment();
            String nivel = RegraNivelFallback.estimar(aluno.totalCursos(), notaAvaliacao).name();
            return new CompetenciaResponse(alunoId, nivel, Map.of(), null, true, ORIGEM_FALLBACK);
        }
    }
}
