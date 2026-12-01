package org.example.grupo_4_gameeducator.recomendacao.application;

import org.example.grupo_4_gameeducator.aluno.api.AlunoDTOs.AlunoResponse;
import org.example.grupo_4_gameeducator.aluno.api.AlunoGateway;
import org.example.grupo_4_gameeducator.recomendacao.api.RecomendacaoDTOs.FonteResponse;
import org.example.grupo_4_gameeducator.recomendacao.api.RecomendacaoDTOs.RecomendacaoRagResponse;
import org.example.grupo_4_gameeducator.recomendacao.application.RecomendadorRagPort.RespostaRag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * AF / RF03 - recomendacao de cursos com RAG. Chamada SINCRONA (o colaborador espera a resposta),
 * com timeout maior que a classificacao porque inclui o LLM. IA fora -> resposta degradada, Core segue no ar.
 */
@Service
public class RecomendacaoRagAppService {

    public static final String ORIGEM_RAG = "RAG";
    public static final String TEXTO_INDISPONIVEL =
            "Servico de IA indisponivel no momento; tente novamente mais tarde.";

    private static final Logger log = LoggerFactory.getLogger(RecomendacaoRagAppService.class);

    private final AlunoGateway alunos;
    private final RecomendadorRagPort rag;

    public RecomendacaoRagAppService(AlunoGateway alunos, RecomendadorRagPort rag) {
        this.alunos = alunos;
        this.rag = rag;
    }

    public RecomendacaoRagResponse recomendar(Long alunoId, String interesses) {
        AlunoResponse aluno = alunos.buscarPorId(alunoId);
        try {
            RespostaRag r = rag.recomendar(alunoId, interesses, aluno.cursosDesbloqueados());
            List<FonteResponse> fontes = r.fontes().stream()
                    .map(f -> new FonteResponse(f.documento(), f.trecho(), f.score()))
                    .toList();
            return new RecomendacaoRagResponse(alunoId, r.texto(), fontes, r.degradado(), ORIGEM_RAG, r.modelo());
        } catch (RecomendadorIndisponivelException ex) {
            log.warn("RAG indisponivel; respondendo em modo degradado: {}", ex.getMessage());
            return new RecomendacaoRagResponse(alunoId, TEXTO_INDISPONIVEL, List.of(), true,
                    RecomendacaoAppService.ORIGEM_FALLBACK, null);
        }
    }
}
