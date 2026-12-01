package org.example.grupo_4_gameeducator.classificacao.internal;

import org.example.grupo_4_gameeducator.classificacao.application.ClassificadorIndisponivelException;
import org.example.grupo_4_gameeducator.classificacao.application.ClassificadorPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;

/**
 * ADAPTER HTTP/JSON para POST /classificar do ia-service (FastAPI + scikit-learn).
 * Timeout curto: a classificacao precisa responder rapido (RNF01) e o ML nunca pode travar o Core.
 */
@Component
public class IaServiceClassificador implements ClassificadorPort {

    private final RestClient client;

    public IaServiceClassificador(
            @Value("${ia.service.url:http://localhost:8000}") String baseUrl,
            @Value("${ia.service.timeout-ms:1500}") int timeoutMs) {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder()
                        .version(HttpClient.Version.HTTP_1_1)
                        .connectTimeout(Duration.ofMillis(timeoutMs))
                        .build());
        factory.setReadTimeout(Duration.ofMillis(timeoutMs));
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    @Override
    public Resultado classificar(Entrada e) {
        IaResposta resposta;
        try {
            resposta = client.post()
                    .uri("/classificar")
                    .body(Map.of(
                            "alunoId", e.alunoId(),
                            "totalCursos", e.totalCursos(),
                            "cursosDesbloqueados", e.cursosDesbloqueados(),
                            "saldoMoedas", e.saldoMoedas(),
                            "notaAvaliacao", e.notaAvaliacao()))
                    .retrieve()
                    .body(IaResposta.class);
        } catch (RestClientException ex) {
            throw new ClassificadorIndisponivelException("ia-service indisponivel: " + ex.getMessage(), ex);
        }
        if (resposta == null || resposta.nivel() == null) {
            throw new ClassificadorIndisponivelException("ia-service respondeu sem nivel", null);
        }
        return new Resultado(resposta.nivel(), resposta.probabilidades(), resposta.versaoModelo());
    }

    public record IaResposta(String nivel, Map<String, Double> probabilidades, String versaoModelo) {}
}
