package org.example.grupo_4_gameeducator.agentes.internal;

import org.example.grupo_4_gameeducator.agentes.application.AgenteIaPort;
import org.example.grupo_4_gameeducator.agentes.application.AgenteIndisponivelException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** ADAPTER HTTP/JSON para POST /agente/orientar do ia-service. Timeout longo: o agente faz varias chamadas. */
@Component
public class IaServiceAgente implements AgenteIaPort {

    private final RestClient client;

    public IaServiceAgente(
            @Value("${ia.service.url:http://localhost:8000}") String baseUrl,
            @Value("${ia.agente.timeout-ms:30000}") int timeoutMs) {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder()
                        .version(HttpClient.Version.HTTP_1_1)
                        .connectTimeout(Duration.ofMillis(timeoutMs))
                        .build());
        factory.setReadTimeout(Duration.ofMillis(timeoutMs));
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    @Override
    public ResultadoOrientacao orientar(Long alunoId, String objetivo, double notaAvaliacao) {
        IaOrientacao resposta;
        try {
            resposta = client.post()
                    .uri("/agente/orientar")
                    .body(Map.of("alunoId", alunoId, "objetivo", objetivo, "notaAvaliacao", notaAvaliacao))
                    .retrieve()
                    .body(IaOrientacao.class);
        } catch (RestClientException ex) {
            throw new AgenteIndisponivelException("agente indisponivel: " + ex.getMessage(), ex);
        }
        if (resposta == null || resposta.plano() == null) {
            throw new AgenteIndisponivelException("agente respondeu sem plano", null);
        }
        List<String> passos = resposta.passos() == null ? List.of() : resposta.passos().stream()
                .map(p -> p.ferramenta() + ": " + p.resumo())
                .toList();
        return new ResultadoOrientacao(resposta.plano(), passos, resposta.degradado());
    }

    public record IaPasso(String ferramenta, String resumo) {}

    public record IaOrientacao(String plano, List<IaPasso> passos, boolean degradado) {}
}
