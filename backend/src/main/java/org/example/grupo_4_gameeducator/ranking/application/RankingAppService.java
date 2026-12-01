package org.example.grupo_4_gameeducator.ranking.application;

import org.example.grupo_4_gameeducator.aluno.api.AlunoDTOs.AlunoResumo;
import org.example.grupo_4_gameeducator.aluno.api.AlunoGateway;
import org.example.grupo_4_gameeducator.ranking.api.RankingDTOs.RankingItemResponse;
import org.example.grupo_4_gameeducator.ranking.domain.PontuacaoRanking;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * RF01 - Ranking. Somente leitura. A regra de pontuacao vive no dominio ({@link PontuacaoRanking});
 * este servico apenas ordena (desempate por nome) e monta a resposta.
 *
 * AF / Estudo de caso 2: usa a leitura LEVE {@link AlunoGateway#listarResumos()} (1 consulta, sem colecoes).
 * No D6 o Grafana mostrou o ranking com 1000 alunos levando ~690 ms a 8 s por causa do N+1 do listarTodos().
 */
@Service
public class RankingAppService {

    private final AlunoGateway alunos;

    public RankingAppService(AlunoGateway alunos) {
        this.alunos = alunos;
    }

    public List<RankingItemResponse> listar() {
        List<AlunoResumo> ordenados = alunos.listarResumos().stream()
                .sorted(Comparator.<AlunoResumo>comparingInt(RankingAppService::pontuacao).reversed()
                        .thenComparing(AlunoResumo::nome))
                .toList();

        return IntStream.range(0, ordenados.size())
                .mapToObj(i -> {
                    AlunoResumo a = ordenados.get(i);
                    return new RankingItemResponse(i + 1, a.id(), a.nome(), a.totalCursos(), a.saldoMoedas(), pontuacao(a));
                })
                .toList();
    }

    static int pontuacao(AlunoResumo aluno) {
        return PontuacaoRanking.calcular(aluno.totalCursos(), aluno.saldoMoedas());
    }
}
