package org.example.grupo_4_gameeducator.agentes.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.example.grupo_4_gameeducator.agentes.api.AgenteDTOs.ConsentimentoRequest;
import org.example.grupo_4_gameeducator.agentes.api.AgenteDTOs.ConsentimentoResponse;
import org.example.grupo_4_gameeducator.agentes.api.AgenteDTOs.OrientacaoRequest;
import org.example.grupo_4_gameeducator.agentes.api.AgenteDTOs.OrientacaoResponse;
import org.example.grupo_4_gameeducator.agentes.application.AgenteAppService;
import org.example.grupo_4_gameeducator.agentes.application.AuditoriaRepositorio.RegistroAuditoria;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Endpoints usados pelo COLABORADOR: autorizar o agente, pedir orientacao e ver a auditoria. */
@RestController
@RequestMapping("/api/alunos")
@Tag(name = "Agente de orientacao", description = "AF / RF04 - Agente de IA com autorizacao do colaborador")
@CrossOrigin(origins = "*")
public class AgenteController {

    private final AgenteAppService service;

    public AgenteController(AgenteAppService service) {
        this.service = service;
    }

    @PutMapping("/{id}/consentimento-agente")
    @Operation(summary = "Autoriza (true) ou revoga (false) o acompanhamento pelo agente de IA")
    public ConsentimentoResponse consentimento(@PathVariable Long id, @Valid @RequestBody ConsentimentoRequest request) {
        return new ConsentimentoResponse(id, service.definirConsentimento(id, request.permitido()));
    }

    @PostMapping("/{id}/orientacao")
    @Operation(summary = "Pede ao agente um plano de estudos (exige consentimento; 403 sem ele)")
    public OrientacaoResponse orientacao(@PathVariable Long id, @Valid @RequestBody OrientacaoRequest request) {
        return service.orientar(id, request.objetivo(), request.notaAvaliacao());
    }

    @GetMapping("/{id}/auditoria-agente")
    @Operation(summary = "Historico de acessos do agente as ferramentas (permitidos e negados)")
    public List<RegistroAuditoria> auditoria(@PathVariable Long id) {
        return service.auditoria(id);
    }
}
