package org.example.grupo_4_gameeducator.agentes.application;

import org.example.grupo_4_gameeducator.agentes.api.AgenteDTOs.ContextoAgenteResponse;
import org.example.grupo_4_gameeducator.agentes.api.AgenteDTOs.OrientacaoResponse;
import org.example.grupo_4_gameeducator.agentes.application.AgenteIaPort.ResultadoOrientacao;
import org.example.grupo_4_gameeducator.agentes.application.AuditoriaRepositorio.RegistroAuditoria;
import org.example.grupo_4_gameeducator.aluno.api.AlunoDTOs.AlunoResponse;
import org.example.grupo_4_gameeducator.aluno.api.AlunoGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.List;

/**
 * AF / RF04 + RNF03 - agentes de IA com autorizacao do colaborador.
 *
 * - O colaborador precisa dar CONSENTIMENTO antes de qualquer acao do agente.
 * - O agente so acessa dados pelas ferramentas /api/agente/**, com TOKEN proprio (nunca pelo banco).
 * - Cada uso de ferramenta e AUDITADO (permitido ou negado).
 * - O contexto entregue ao agente e MINIMO (sem historico, notificacoes ou dados de plano).
 */
@Service
public class AgenteAppService {

    private static final Logger log = LoggerFactory.getLogger(AgenteAppService.class);

    private final AlunoGateway alunos;
    private final ConsentimentoRepositorio consentimentos;
    private final AuditoriaRepositorio auditoria;
    private final AgenteIaPort agente;
    private final Clock relogio;
    private final byte[] tokenEsperado;

    public AgenteAppService(AlunoGateway alunos, ConsentimentoRepositorio consentimentos, AuditoriaRepositorio auditoria,
                            AgenteIaPort agente, Clock relogio,
                            @Value("${agente.token:dev-token-agente}") String tokenEsperado) {
        this.alunos = alunos;
        this.consentimentos = consentimentos;
        this.auditoria = auditoria;
        this.agente = agente;
        this.relogio = relogio;
        this.tokenEsperado = tokenEsperado.getBytes(StandardCharsets.UTF_8);
    }

    public boolean definirConsentimento(Long alunoId, boolean permitido) {
        alunos.buscarPorId(alunoId);  // valida que o colaborador existe (400 se nao existir)
        consentimentos.definir(alunoId, permitido);
        return permitido;
    }

    /** Disparado pelo colaborador: o Core verifica o consentimento e aciona o agente no ia-service. */
    public OrientacaoResponse orientar(Long alunoId, String objetivo, double notaAvaliacao) {
        alunos.buscarPorId(alunoId);
        if (!consentimentos.permitido(alunoId)) {
            throw new ConsentimentoAusenteException(alunoId);
        }
        try {
            ResultadoOrientacao r = agente.orientar(alunoId, objetivo, notaAvaliacao);
            return new OrientacaoResponse(alunoId, r.plano(), r.passos(), r.degradado());
        } catch (AgenteIndisponivelException ex) {
            log.warn("Agente de IA indisponivel: {}", ex.getMessage());
            return new OrientacaoResponse(alunoId, "Agente de orientacao indisponivel no momento.", List.of(), true);
        }
    }

    /** Portao de TODA ferramenta do agente: token + consentimento + auditoria. */
    public void autorizarFerramenta(String token, Long alunoId, String ferramenta) {
        if (token == null || !MessageDigest.isEqual(tokenEsperado, token.getBytes(StandardCharsets.UTF_8))) {
            auditar(alunoId, ferramenta, false, "token invalido");
            throw new TokenAgenteInvalidoException();
        }
        if (!consentimentos.permitido(alunoId)) {
            auditar(alunoId, ferramenta, false, "sem consentimento");
            throw new ConsentimentoAusenteException(alunoId);
        }
        auditar(alunoId, ferramenta, true, "ok");
    }

    /** Dados MINIMOS para o agente (minimizacao de dados pessoais). */
    public ContextoAgenteResponse contexto(Long alunoId) {
        AlunoResponse a = alunos.buscarPorId(alunoId);
        return new ContextoAgenteResponse(a.id(), a.nome(), a.totalCursos(), a.cursosDesbloqueados().size(), a.saldoMoedas());
    }

    public List<RegistroAuditoria> auditoria(Long alunoId) {
        return auditoria.listar(alunoId);
    }

    private void auditar(Long alunoId, String ferramenta, boolean permitido, String motivo) {
        auditoria.registrar(new RegistroAuditoria(alunoId, ferramenta, permitido, motivo, relogio.instant()));
    }
}
