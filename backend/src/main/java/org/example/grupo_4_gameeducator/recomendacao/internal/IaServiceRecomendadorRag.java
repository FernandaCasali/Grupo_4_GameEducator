package org.example.grupo_4_gameeducator.recomendacao.internal;

import org.example.grupo_4_gameeducator.recomendacao.application.RecomendadorIndisponivelException;
import org.example.grupo_4_gameeducator.recomendacao.application.RecomendadorRagPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** ADAPTER HTTP/JSON para POST /rag/recomendar do ia-service. Timeout maior: inclui a chamada ao LLM. */
@Component
public class IaServiceRecomendadorRag implements RecomendadorRagPort {

    private final RestClient client;

    public IaServiceRecomendadorRag(
            @Value("${ia.service.url:http://localhost:8000}") String baseUrl,
            @Value("${ia.rag.timeout-ms:15000}") int timeoutMs) {
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder()
                        .version(HttpClient.Version.HTTP_1_1)
                        .connectTimeout(Duration.ofMillis(timeoutMs))
                        .build());
        factory.setReadTimeout(Duration.ofMillis(timeoutMs));
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    @Override
    public RespostaRag recomendar(Long alunoId, String interesses, List<String> cursosDoAluno) {
        IaRespostaRag resposta;
        try {
            resposta = client.post()
                    .uri("/rag/recomendar")
                    .body(Map.of("alunoId", alunoId, "interesses", interesses, "cursosConcluidos", cursosDoAluno))
                    .retrieve()
                    .body(IaRespostaRag.class);
        } catch (RestClientException ex) {
            throw new RecomendadorIndisponivelException("ia-service (RAG) indisponivel: " + ex.getMessage(), ex);
        }
        if (resposta == null || resposta.resposta() == null) {
            throw new RecomendadorIndisponivelException("ia-service (RAG) respondeu sem texto", null);
        }
        List<Fonte> fontes = resposta.fontes() == null ? List.of() : resposta.fontes().stream()
                .map(f -> new Fonte(f.documento(), f.trecho(), f.score()))
                .toList();
        return new RespostaRag(resposta.resposta(), fontes, resposta.degradado(), resposta.modelo());
    }

    public record IaFonte(String documento, String trecho, double score) {}

    public record IaRespostaRag(String resposta, List<IaFonte> fontes, boolean degradado, String modelo) {}
}
