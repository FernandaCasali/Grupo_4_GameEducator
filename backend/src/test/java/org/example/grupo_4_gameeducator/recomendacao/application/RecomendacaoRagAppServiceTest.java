package org.example.grupo_4_gameeducator.recomendacao.application;

import org.example.grupo_4_gameeducator.aluno.api.AlunoDTOs.CriarAlunoRequest;
import org.example.grupo_4_gameeducator.aluno.application.AlunoAppService;
import org.example.grupo_4_gameeducator.aluno.domain.Curso;
import org.example.grupo_4_gameeducator.aluno.internal.persistence.InMemoryAlunoRepositorio;
import org.example.grupo_4_gameeducator.recomendacao.application.RecomendadorRagPort.Fonte;
import org.example.grupo_4_gameeducator.recomendacao.application.RecomendadorRagPort.RespostaRag;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/** RF03: recomendacao com RAG; IA fora -> degradado, sem derrubar o Core. */
class RecomendacaoRagAppServiceTest {

    private AlunoAppService alunos;
    private Long alunoId;

    @BeforeEach
    void setUp() {
        alunos = new AlunoAppService(new InMemoryAlunoRepositorio());
        alunoId = alunos.criar(new CriarAlunoRequest("Carolina", "Basico", 10)).id();
    }

    @Test
    void devolveTextoEFontesDoRag() {
        alunos.atualizar(alunoId, a -> a.getCursosDesbloqueados().add(new Curso("Logica")));
        AtomicReference<String> interessesRecebidos = new AtomicReference<>();
        AtomicReference<List<String>> cursosRecebidos = new AtomicReference<>();
        RecomendadorRagPort rag = (id, interesses, cursos) -> {
            interessesRecebidos.set(interesses);
            cursosRecebidos.set(cursos);
            return new RespostaRag("Faca a trilha Backend", List.of(new Fonte("catalogo-de-trilhas.md", "Backend...", 0.7)),
                    false, "gemini-2.5-flash");
        };

        var resp = new RecomendacaoRagAppService(alunos, rag).recomendar(alunoId, "backend");

        assertEquals("Faca a trilha Backend", resp.texto());
        assertEquals("catalogo-de-trilhas.md", resp.fontes().get(0).documento());
        assertEquals(0.7, resp.fontes().get(0).score());
        assertEquals(RecomendacaoRagAppService.ORIGEM_RAG, resp.origem());
        assertEquals("gemini-2.5-flash", resp.modelo());
        assertFalse(resp.degradado());
        assertEquals("backend", interessesRecebidos.get());
        assertEquals(List.of("Logica"), cursosRecebidos.get());
    }

    @Test
    void iaForaDoArDevolveRespostaDegradada() {
        RecomendadorRagPort fora = (id, interesses, cursos) -> {
            throw new RecomendadorIndisponivelException("timeout", null);
        };

        var resp = new RecomendacaoRagAppService(alunos, fora).recomendar(alunoId, "backend");

        assertTrue(resp.degradado());
        assertEquals(RecomendacaoRagAppService.TEXTO_INDISPONIVEL, resp.texto());
        assertEquals(RecomendacaoAppService.ORIGEM_FALLBACK, resp.origem());
        assertTrue(resp.fontes().isEmpty());
        assertNull(resp.modelo());
    }

    @Test
    void alunoInexistenteNaoChamaARag() {
        RecomendadorRagPort rag = (id, interesses, cursos) -> fail("nao deveria chamar a RAG");
        var service = new RecomendacaoRagAppService(alunos, rag);

        assertThrows(IllegalArgumentException.class, () -> service.recomendar(999L, "x"));
    }
}
