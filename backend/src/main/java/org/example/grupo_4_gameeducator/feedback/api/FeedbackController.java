package org.example.grupo_4_gameeducator.feedback.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.grupo_4_gameeducator.feedback.api.FeedbackDTOs.FeedbackResponse;
import org.example.grupo_4_gameeducator.feedback.application.FeedbackAppService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/alunos")
@Tag(name = "Feedback IA (Spring AI)", description = "AF - Feedback personalizado de desempenho gerado no Core com Spring AI")
@CrossOrigin(origins = "*")
public class FeedbackController {

    private final FeedbackAppService service;

    public FeedbackController(FeedbackAppService service) {
        this.service = service;
    }

    @GetMapping("/{id}/feedback-ia")
    @Operation(summary = "Feedback de desempenho (Spring AI + Gemini); por regra se o LLM estiver fora. nota: 0 a 10")
    public FeedbackResponse feedback(@PathVariable Long id, @RequestParam double nota) {
        return service.gerar(id, nota);
    }
}
