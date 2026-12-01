package org.example.grupo_4_gameeducator.treinamento.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.example.grupo_4_gameeducator.treinamento.api.TreinamentoDTOs.SolicitarTreinamentoRequest;
import org.example.grupo_4_gameeducator.treinamento.api.TreinamentoDTOs.TreinamentoResponse;
import org.example.grupo_4_gameeducator.treinamento.application.TreinamentoAppService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ml/treinamentos")
@Tag(name = "Treinamento ML", description = "AF / RF05 - Treino assincrono do modelo via RabbitMQ")
@CrossOrigin(origins = "*")
public class TreinamentoController {

    static final int SEED_PADRAO = 42;

    private final TreinamentoAppService service;

    public TreinamentoController(TreinamentoAppService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Solicita um treino; responde 202 na hora (o treino roda no ml-worker)")
    public ResponseEntity<TreinamentoResponse> solicitar(@Valid @RequestBody(required = false) SolicitarTreinamentoRequest request) {
        int seed = request == null || request.seed() == null ? SEED_PADRAO : request.seed();
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(TreinamentoResponse.de(service.solicitar(seed)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Acompanha o andamento de uma solicitacao de treino (RF05)")
    public TreinamentoResponse consultar(@PathVariable String id) {
        return TreinamentoResponse.de(service.consultar(id));
    }

    @GetMapping
    @Operation(summary = "Lista as solicitacoes de treino")
    public List<TreinamentoResponse> listar() {
        return service.listar().stream().map(TreinamentoResponse::de).toList();
    }
}
