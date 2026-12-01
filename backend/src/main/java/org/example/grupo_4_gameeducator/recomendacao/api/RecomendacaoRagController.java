package org.example.grupo_4_gameeducator.recomendacao.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.grupo_4_gameeducator.recomendacao.api.RecomendacaoDTOs.RecomendacaoRagResponse;
import org.example.grupo_4_gameeducator.recomendacao.application.RecomendacaoRagAppService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/alunos")
@Tag(name = "Recomendacao RAG", description = "AF / RF03 - Recomendacao com documentos institucionais + LLM")
@CrossOrigin(origins = "*")
public class RecomendacaoRagController {

    private final RecomendacaoRagAppService service;

    public RecomendacaoRagController(RecomendacaoRagAppService service) {
        this.service = service;
    }

    @GetMapping("/{id}/recomendacoes-rag")
    @Operation(summary = "Recomenda cursos com base nos documentos institucionais (RAG + Gemini)")
    public RecomendacaoRagResponse recomendar(@PathVariable Long id,
                                              @RequestParam(defaultValue = "minha proxima trilha") String interesses) {
        return service.recomendar(id, interesses);
    }
}
