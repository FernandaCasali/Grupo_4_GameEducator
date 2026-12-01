package org.example.grupo_4_gameeducator.classificacao.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.example.grupo_4_gameeducator.classificacao.api.ClassificacaoDTOs.ClassificarRequest;
import org.example.grupo_4_gameeducator.classificacao.api.ClassificacaoDTOs.CompetenciaResponse;
import org.example.grupo_4_gameeducator.classificacao.application.ClassificacaoAppService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/alunos")
@Tag(name = "Classificacao", description = "AF / RF02 - Nivel de competencia com Machine Learning")
@CrossOrigin(origins = "*")
public class ClassificacaoController {

    private final ClassificacaoAppService service;

    public ClassificacaoController(ClassificacaoAppService service) {
        this.service = service;
    }

    @PostMapping("/{id}/competencia")
    @Operation(summary = "Classifica o nivel de competencia (ML); modo degradado se o ML estiver fora")
    public CompetenciaResponse classificar(@PathVariable Long id, @Valid @RequestBody ClassificarRequest request) {
        return service.classificar(id, request.notaAvaliacao());
    }
}
