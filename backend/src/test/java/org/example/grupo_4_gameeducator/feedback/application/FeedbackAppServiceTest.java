package org.example.grupo_4_gameeducator.feedback.application;

import org.example.grupo_4_gameeducator.aluno.api.AlunoDTOs.CriarAlunoRequest;
import org.example.grupo_4_gameeducator.aluno.application.AlunoAppService;
import org.example.grupo_4_gameeducator.aluno.domain.Curso;
import org.example.grupo_4_gameeducator.aluno.internal.persistence.InMemoryAlunoRepositorio;
import org.example.grupo_4_gameeducator.classificacao.application.ClassificacaoAppService;
import org.example.grupo_4_gameeducator.classificacao.application.ClassificadorIndisponivelException;
import org.example.grupo_4_gameeducator.classificacao.application.ClassificadorPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/** Aluno em memoria, classificador FAKE e gerador de texto FAKE: sem Spring, sem rede, sem LLM. */
class FeedbackAppServiceTest {

    private AlunoAppService alunos;
    private ClassificacaoAppService classificacao;
    private Long alunoId;

    @BeforeEach
    void setUp() {
        alunos = new AlunoAppService(new InMemoryAlunoRepositorio());
        alunoId = alunos.criar(new CriarAlunoRequest("Carolina", "Basico", 20)).id();
        alunos.atualizar(alunoId, a -> {
            a.setTotalCursos(12);
            a.adicionarMoedas(300);
            a.getCursosDesbloqueados().add(new Curso("Java (bonus 1)"));
        });
        ClassificadorPort modelo = entrada -> new ClassificadorPort.Resultado("AVANCADO", Map.of("AVANCADO", 0.9), "logreg-x");
        classificacao = new ClassificacaoAppService(alunos, modelo);
    }

    private static GeradorTextoPort gerador(AtomicReference<String> promptRecebido, String resposta) {
        return new GeradorTextoPort() {
            @Override
            public String gerar(String prompt) {
                promptRecebido.set(prompt);
                return resposta;
            }

            @Override
            public String modelo() {
                return "gemini-3.8-flash";
            }
        };
    }

    @Test
    void deveGerarOFeedbackComOLlmUsandoDadosENivel() {
        AtomicReference<String> prompt = new AtomicReference<>();
        var service = new FeedbackAppService(alunos, classificacao, gerador(prompt, "Otimo trabalho, Carolina."));

        var resp = service.gerar(alunoId, 9.0);

        assertEquals(alunoId, resp.alunoId());
        assertEquals("AVANCADO", resp.nivel());
        assertEquals("Otimo trabalho, Carolina.", resp.feedback());
        assertFalse(resp.degradado());
        assertEquals(FeedbackAppService.ORIGEM_SPRING_AI, resp.origem());
        assertEquals("gemini-3.8-flash", resp.modelo());
        assertTrue(prompt.get().contains("Nome: Carolina"));
        assertTrue(prompt.get().contains("Nivel de competencia: AVANCADO"));
        assertTrue(prompt.get().contains("Cursos bonus desbloqueados: 1"));
    }

    @Test
    void deveDegradarParaARegraQuandoOLlmEstaFora() {
        GeradorTextoPort fora = new GeradorTextoPort() {
            @Override
            public String gerar(String prompt) {
                throw new GeradorTextoIndisponivelException("503 UNAVAILABLE", null);
            }

            @Override
            public String modelo() {
                return "gemini-3.8-flash";
            }
        };

        var resp = new FeedbackAppService(alunos, classificacao, fora).gerar(alunoId, 9.0);

        assertTrue(resp.degradado());
        assertEquals(FeedbackAppService.ORIGEM_FALLBACK, resp.origem());
        assertNull(resp.modelo());
        assertEquals("AVANCADO", resp.nivel());
        assertTrue(resp.feedback().startsWith("Carolina, voce ja concluiu 12 curso(s)"));
    }

    @Test
    void nivelVemDaRegraQuandoOMlTambemEstaFora() {
        ClassificadorPort mlFora = entrada -> {
            throw new ClassificadorIndisponivelException("ml fora", null);
        };
        var service = new FeedbackAppService(alunos, new ClassificacaoAppService(alunos, mlFora),
                gerador(new AtomicReference<>(), "ok"));

        assertEquals("INTERMEDIARIO", service.gerar(alunoId, 6.0).nivel());
    }

    @Test
    void notaForaDe0A10EhRejeitadaSemChamarOLlm() {
        GeradorTextoPort naoDeveSerChamado = new GeradorTextoPort() {
            @Override
            public String gerar(String prompt) {
                return fail("o LLM nao deveria ser chamado");
            }

            @Override
            public String modelo() {
                return fail("o LLM nao deveria ser chamado");
            }
        };
        var service = new FeedbackAppService(alunos, classificacao, naoDeveSerChamado);

        assertThrows(IllegalArgumentException.class, () -> service.gerar(alunoId, -0.5));
        assertThrows(IllegalArgumentException.class, () -> service.gerar(alunoId, 10.5));
        assertThrows(IllegalArgumentException.class, () -> service.gerar(alunoId, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> service.gerar(999L, 5.0));
    }
}
