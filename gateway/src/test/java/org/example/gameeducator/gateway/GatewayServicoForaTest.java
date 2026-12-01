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

/** ia-service fora do ar (porta fechada): o gateway responde 503 em JSON, nunca 500. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayServicoForaTest {

    @DynamicPropertySource
    static void destinos(DynamicPropertyRegistry registro) {
        registro.add("gateway.ia-url", () -> "http://127.0.0.1:1");
    }

    @LocalServerPort
    int porta;

    @Test
    void servicoForaDoArDa503ComMensagem() throws Exception {
        var resp = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + porta + "/ia/health")).GET().build(),
                HttpResponse.BodyHandlers.ofString());

        assertEquals(503, resp.statusCode());
        assertTrue(resp.body().contains("indisponivel"));
        assertTrue(resp.body().contains("\"rota\":\"ia\""));
    }

    @Test
    void mainSobeAAplicacao() {
        assertDoesNotThrow(() -> GatewayApplication.main(new String[]{
                "--server.port=0", "--spring.main.web-application-type=none"}));
    }
}
