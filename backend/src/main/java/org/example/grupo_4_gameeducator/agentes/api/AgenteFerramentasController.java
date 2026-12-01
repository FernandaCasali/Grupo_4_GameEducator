package org.example.grupo_4_gameeducator.agentes.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.grupo_4_gameeducator.agentes.api.AgenteDTOs.ContextoAgenteResponse;
import org.example.grupo_4_gameeducator.agentes.application.AgenteAppService;
import org.example.grupo_4_gameeducator.classificacao.api.ClassificacaoDTOs.CompetenciaResponse;
import org.example.grupo_4_gameeducator.classificacao.application.ClassificacaoAppService;
import org.example.grupo_4_gameeducator.recomendacao.api.RecomendacaoDTOs.RecomendacaoRagResponse;
import org.example.grupo_4_gameeducator.recomendacao.application.RecomendacaoRagAppService;
import org.springframework.web.bind.annotation.*;

/**
 * FERRAMENTAS do agente de IA (chamadas pelo ia-service, nao pelo colaborador).
 * Todas passam pelo mesmo portao: header X-Agente-Token + consentimento do colaborador + auditoria.
 */
@RestController
@RequestMapping("/api/agente/alunos/{id}")
@Tag(name = "Ferramentas do agente", description = "AF / RNF03 - Acesso controlado do agente aos dados")
public class AgenteFerramentasController {

    static final String HEADER_TOKEN = "X-Agente-Token";

    private final AgenteAppService agentes;
    private final ClassificacaoAppService classificacao;
    private final RecomendacaoRagAppService recomendacao;

    public AgenteFerramentasController(AgenteAppService agentes, ClassificacaoAppService classificacao,
                                       RecomendacaoRagAppService recomendacao) {
        this.agentes = agentes;
        this.classificacao = classificacao;
        this.recomendacao = recomendacao;
    }

    @GetMapping("/contexto")
    @Operation(summary = "Ferramenta: dados minimos do colaborador")
    public ContextoAgenteResponse contexto(@RequestHeader(value = HEADER_TOKEN, required = false) String token,
                                           @PathVariable Long id) {
        agentes.autorizarFerramenta(token, id, "contexto");
        return agentes.contexto(id);
    }

    @GetMapping("/competencia")
    @Operation(summary = "Ferramenta: classificacao de competencia (ML)")
    public CompetenciaResponse competencia(@RequestHeader(value = HEADER_TOKEN, required = false) String token,
                                           @PathVariable Long id, @RequestParam double nota) {
        agentes.autorizarFerramenta(token, id, "competencia");
        return classificacao.classificar(id, nota);
    }

    @GetMapping("/recomendacoes")
    @Operation(summary = "Ferramenta: recomendacao com RAG")
    public RecomendacaoRagResponse recomendacoes(@RequestHeader(value = HEADER_TOKEN, required = false) String token,
                                                 @PathVariable Long id, @RequestParam String interesses) {
        agentes.autorizarFerramenta(token, id, "recomendacoes");
        return recomendacao.recomendar(id, interesses);
    }
}
