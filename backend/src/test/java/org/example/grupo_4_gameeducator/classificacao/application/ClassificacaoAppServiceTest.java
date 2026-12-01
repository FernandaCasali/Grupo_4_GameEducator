package org.example.grupo_4_gameeducator.classificacao.application;

import org.example.grupo_4_gameeducator.aluno.api.AlunoDTOs.CriarAlunoRequest;
import org.example.grupo_4_gameeducator.aluno.application.AlunoAppService;
import org.example.grupo_4_gameeducator.aluno.domain.Curso;
import org.example.grupo_4_gameeducator.aluno.internal.persistence.InMemoryAlunoRepositorio;
import org.example.grupo_4_gameeducator.classificacao.application.ClassificadorPort.Entrada;
import org.example.grupo_4_gameeducator.classificacao.application.ClassificadorPort.Resultado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/** Roda com o adapter de aluno em memoria e um classificador FAKE: sem Spring, sem rede, sem Python. */
class ClassificacaoAppServiceTest {

    private AlunoAppService alunos;
    private Long alunoId;

    @BeforeEach
    void setUp() {
        alunos = new AlunoAppService(new InMemoryAlunoRepositorio());
        alunoId = alunos.criar(new CriarAlunoRequest("Carolina", "Basico", 20)).id();
        alunos.atualizar(alunoId, a -> {
            a.setTotalCursos(12);
            a.adicionarMoedas(300);
            a.getCursosDesbloqueados().add(new Curso("Java (bonus 1)"));
            a.getCursosDesbloqueados().add(new Curso("Java (bonus 2)"));
        });
    }

    @Test
    void deveMontarAEntradaComOsDadosDoAlunoEDevolverOResultadoDoModelo() {
        AtomicReference<Entrada> recebida = new AtomicReference<>();
        ClassificadorPort modelo = entrada -> {
            recebida.set(entrada);
            return new Resultado("AVANCADO", Map.of("AVANCADO", 0.9), "logreg-teste");
        };

        var resp = new ClassificacaoAppService(alunos, modelo).classificar(alunoId, 9.0);

        assertEquals(new Entrada(alunoId, 12, 2, 300, 9.0), recebida.get());
        assertEquals("AVANCADO", resp.nivel());
        assertEquals(0.9, resp.probabilidades().get("AVANCADO"));
        assertEquals("logreg-teste", resp.versaoModelo());
        assertFalse(resp.degradado());
        assertEquals(ClassificacaoAppService.ORIGEM_ML, resp.origem());
    }

    @Test
    void deveDegradarParaARegraQuandoOModeloEstaFora() {
        ClassificadorPort fora = entrada -> {
            throw new ClassificadorIndisponivelException("fora do ar", null);
        };

        var resp = new ClassificacaoAppService(alunos, fora).classificar(alunoId, 9.0);

        assertTrue(resp.degradado());
        assertEquals(ClassificacaoAppService.ORIGEM_FALLBACK, resp.origem());
        assertEquals("AVANCADO", resp.nivel());      // regra: nota >= 8 e 12 cursos
        assertTrue(resp.probabilidades().isEmpty());
        assertNull(resp.versaoModelo());
    }

    @Test
    void alunoInexistenteNaoChamaOModelo() {
        ClassificadorPort naoDeveSerChamado = entrada -> fail("o modelo nao deveria ser chamado");
        var service = new ClassificacaoAppService(alunos, naoDeveSerChamado);

        assertThrows(IllegalArgumentException.class, () -> service.classificar(999L, 5.0));
    }
}
