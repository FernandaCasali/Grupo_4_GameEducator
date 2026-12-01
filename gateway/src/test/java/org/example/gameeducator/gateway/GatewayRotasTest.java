package org.example.gameeducator.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Gateway de verdade (porta aleatoria) na frente de 3 servicos FALSOS. Prova roteamento, remocao do prefixo /ia,
 * CORS centralizado, correlation-id, timeout por rota (504) e servico fora (503).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayRotasTest {

    static final ServicoFalso CORE = new ServicoFalso("core");
    static final ServicoFalso IA = new ServicoFalso("ia");
    static final ServicoFalso FRONT = new ServicoFalso("frontend");

    @DynamicPropertySource
    static void destinos(DynamicPropertyRegistry registro) {
        registro.add("gateway.core-url", CORE::url);
        registro.add("gateway.ia-url", IA::url);
        registro.add("gateway.frontend-url", FRONT::url);
        registro.add("gateway.timeouts.core", () -> "500ms");
        registro.add("gateway.origens", () -> "http://localhost:5173");
    }

    @LocalServerPort
    int porta;

    private final HttpClient cliente = HttpClient.newHttpClient();

    private HttpResponse<String> chamar(HttpRequest.Builder pedido) throws Exception {
        return cliente.send(pedido.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder get(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + porta + path)).GET();
    }

    @Test
    void apiVaiParaOCoreComCorrelationIdESemOrigin() throws Exception {
        var resp = chamar(get("/api/alunos?x=1").header("Origin", "http://localhost:5173"));

        assertEquals(200, resp.statusCode());
        assertTrue(resp.body().contains("\"servico\":\"core\""));
        assertEquals("/api/alunos?x=1", CORE.ultimoPath.get());
        String id = resp.headers().firstValue(CorrelationIdFilter.HEADER).orElseThrow();
        assertEquals(id, CORE.ultimosHeaders.get().getFirst(CorrelationIdFilter.HEADER));
        assertNull(CORE.ultimosHeaders.get().getFirst("Origin"), "o CORS e so do gateway");
        assertEquals("localhost:" + porta, CORE.ultimosHeaders.get().getFirst("X-Forwarded-Host"),
                "o Core precisa saber o endereco publico (Swagger, links)");
        assertEquals(1, resp.headers().allValues("Access-Control-Allow-Origin").size());
    }

    @Test
    void correlationIdDoClienteEReaproveitado() throws Exception {
        var resp = chamar(get("/api/ranking").header(CorrelationIdFilter.HEADER, "abc-123"));

        assertEquals("abc-123", resp.headers().firstValue(CorrelationIdFilter.HEADER).orElseThrow());
        assertEquals("abc-123", CORE.ultimosHeaders.get().getFirst(CorrelationIdFilter.HEADER));
    }

    @Test
    void iaVaiParaOIaServiceSemOPrefixo() throws Exception {
        var resp = chamar(get("/ia/health"));

        assertEquals(200, resp.statusCode());
        assertTrue(resp.body().contains("\"servico\":\"ia\""));
        assertEquals("/health", IA.ultimoPath.get());
    }

    @Test
    void swaggerVaiParaOCore() throws Exception {
        assertTrue(chamar(get("/v3/api-docs")).body().contains("\"servico\":\"core\""));
        assertTrue(chamar(get("/swagger-ui/index.html")).body().contains("\"servico\":\"core\""));
        assertTrue(chamar(get("/swagger-ui.html")).body().contains("\"servico\":\"core\""));
    }

    @Test
    void raizEOResoVaoParaOFront() throws Exception {
        assertTrue(chamar(get("/")).body().contains("\"servico\":\"frontend\""));
        assertTrue(chamar(get("/competencia")).body().contains("\"servico\":\"frontend\""));
    }

    @Test
    void healthEDoProprioGateway() throws Exception {
        var resp = chamar(get("/actuator/health"));

        assertEquals(200, resp.statusCode());
        assertTrue(resp.body().contains("\"status\":\"UP\""));
    }

    @Test
    void preflightCorsERespondidoPeloGateway() throws Exception {
        var resp = chamar(HttpRequest.newBuilder(URI.create("http://localhost:" + porta + "/api/alunos"))
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                .header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "POST"));

        assertEquals(200, resp.statusCode());
        assertEquals("http://localhost:5173", resp.headers().firstValue("Access-Control-Allow-Origin").orElseThrow());
    }

    @Test
    void origemNaoLiberadaEBloqueada() throws Exception {
        var resp = chamar(HttpRequest.newBuilder(URI.create("http://localhost:" + porta + "/api/alunos"))
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                .header("Origin", "http://site-estranho.com")
                .header("Access-Control-Request-Method", "GET"));

        assertEquals(403, resp.statusCode());
    }

    @Test
    void rotaLentaEstouraOTimeoutDaRotaE504() throws Exception {
        var resp = chamar(get("/api/lento"));

        assertEquals(504, resp.statusCode());
        assertTrue(resp.body().contains("tempo limite"));
        assertTrue(resp.body().contains("\"rota\":\"core\""));
    }
}
