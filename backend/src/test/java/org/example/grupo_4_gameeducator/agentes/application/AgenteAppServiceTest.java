package org.example.grupo_4_gameeducator.agentes.application;

import org.example.grupo_4_gameeducator.agentes.application.AgenteIaPort.ResultadoOrientacao;
import org.example.grupo_4_gameeducator.agentes.application.AuditoriaRepositorio.RegistroAuditoria;
import org.example.grupo_4_gameeducator.agentes.internal.MemoriaAuditoriaRepositorio;
import org.example.grupo_4_gameeducator.agentes.internal.MemoriaConsentimentoRepositorio;
import org.example.grupo_4_gameeducator.aluno.api.AlunoDTOs.CriarAlunoRequest;
import org.example.grupo_4_gameeducator.aluno.application.AlunoAppService;
import org.example.grupo_4_gameeducator.aluno.domain.Curso;
import org.example.grupo_4_gameeducator.aluno.internal.persistence.InMemoryAlunoRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** RF04 + RNF03: o agente so age com consentimento, so acessa dados com token e tudo fica auditado. */
class AgenteAppServiceTest {

    private static final String TOKEN = "token-de-teste";
    private static final Instant AGORA = Instant.parse("2026-11-27T12:00:00Z");

    private AlunoAppService alunos;
    private MemoriaAuditoriaRepositorio auditoria;
    private Long alunoId;
    private AgenteIaPort agente = (id, objetivo, nota) -> new ResultadoOrientacao("Plano X", List.of("contexto: ok"), false);

    @BeforeEach
    void setUp() {
        alunos = new AlunoAppService(new InMemoryAlunoRepositorio());
        alunoId = alunos.criar(new CriarAlunoRequest("Carolina", "Basico", 10)).id();
        auditoria = new MemoriaAuditoriaRepositorio();
    }

    private AgenteAppService service() {
        return new AgenteAppService(alunos, new MemoriaConsentimentoRepositorio(), auditoria, agente,
                Clock.fixed(AGORA, ZoneOffset.UTC), TOKEN);
    }

    @Test
    void semConsentimentoOAgenteNaoEhAcionado() {
        agente = (id, objetivo, nota) -> fail("o agente nao deveria ser chamado");
        var service = service();

        assertThrows(ConsentimentoAusenteException.class, () -> service.orientar(alunoId, "backend", 7.0));
    }

    @Test
    void comConsentimentoDevolveOPlanoDoAgente() {
        var service = service();
        assertTrue(service.definirConsentimento(alunoId, true));

        var resp = service.orientar(alunoId, "backend", 7.0);

        assertEquals(alunoId, resp.alunoId());
        assertEquals("Plano X", resp.plano());
        assertEquals(List.of("contexto: ok"), resp.passos());
        assertFalse(resp.degradado());
    }

    @Test
    void agenteForaDoArDevolveRespostaDegradada() {
        agente = (id, objetivo, nota) -> {
            throw new AgenteIndisponivelException("timeout", null);
        };
        var service = service();
        service.definirConsentimento(alunoId, true);

        var resp = service.orientar(alunoId, "backend", 7.0);

        assertTrue(resp.degradado());
        assertTrue(resp.passos().isEmpty());
    }

    @Test
    void consentimentoRevogadoVoltaABloquear() {
        var service = service();
        service.definirConsentimento(alunoId, true);
        assertFalse(service.definirConsentimento(alunoId, false));

        assertThrows(ConsentimentoAusenteException.class, () -> service.orientar(alunoId, "x", 5.0));
    }

    @Test
    void consentimentoParaAlunoInexistenteDaErro() {
        var service = service();

        assertThrows(IllegalArgumentException.class, () -> service.definirConsentimento(999L, true));
    }

    @Test
    void ferramentaSemTokenOuComTokenErradoEhNegadaEAuditada() {
        var service = service();
        service.definirConsentimento(alunoId, true);

        assertThrows(TokenAgenteInvalidoException.class, () -> service.autorizarFerramenta(null, alunoId, "contexto"));
        assertThrows(TokenAgenteInvalidoException.class, () -> service.autorizarFerramenta("errado", alunoId, "contexto"));

        List<RegistroAuditoria> registros = service.auditoria(alunoId);
        assertEquals(2, registros.size());
        assertFalse(registros.get(0).permitido());
        assertEquals("token invalido", registros.get(0).motivo());
        assertEquals(AGORA, registros.get(0).em());
    }

    @Test
    void ferramentaSemConsentimentoEhNegadaEAuditada() {
        var service = service();

        assertThrows(ConsentimentoAusenteException.class, () -> service.autorizarFerramenta(TOKEN, alunoId, "competencia"));

        RegistroAuditoria r = service.auditoria(alunoId).get(0);
        assertFalse(r.permitido());
        assertEquals("sem consentimento", r.motivo());
        assertEquals("competencia", r.ferramenta());
    }

    @Test
    void ferramentaAutorizadaTambemEhAuditada() {
        var service = service();
        service.definirConsentimento(alunoId, true);

        service.autorizarFerramenta(TOKEN, alunoId, "recomendacoes");

        RegistroAuditoria r = service.auditoria(alunoId).get(0);
        assertTrue(r.permitido());
        assertEquals("ok", r.motivo());
    }

    @Test
    void contextoEntregaSoOsDadosMinimos() {
        alunos.atualizar(alunoId, a -> a.getCursosDesbloqueados().add(new Curso("Logica")));

        var ctx = service().contexto(alunoId);

        assertEquals(alunoId, ctx.alunoId());
        assertEquals("Carolina", ctx.nome());
        assertEquals(alunos.buscarPorId(alunoId).totalCursos(), ctx.totalCursos());
        assertEquals(alunos.buscarPorId(alunoId).saldoMoedas(), ctx.saldoMoedas());
        assertEquals(1, ctx.cursosDesbloqueados());
    }
}
