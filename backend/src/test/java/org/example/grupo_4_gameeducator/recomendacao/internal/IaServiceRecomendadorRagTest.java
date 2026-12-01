package org.example.grupo_4_gameeducator.recomendacao.internal;

import com.sun.net.httpserver.HttpServer;
import org.example.grupo_4_gameeducator.recomendacao.application.RecomendadorIndisponivelException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/** Contrato do ADAPTER RAG contra um servidor HTTP falso (JDK), sem Python e sem Gemini. */
class IaServiceRecomendadorRagTest {

    private HttpServer servidor;
    private final AtomicReference<String> corpoRecebido = new AtomicReference<>();

    @AfterEach
    void parar() {
        if (servidor != null) {
            servidor.stop(0);
        }
    }

    private String subir(int status, String corpo) throws Exception {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/rag/recomendar", troca -> {
            corpoRecebido.set(new String(troca.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = corpo.getBytes(StandardCharsets.UTF_8);
            troca.getResponseHeaders().add("Content-Type", "application/json");
            troca.sendResponseHeaders(status, bytes.length);
            troca.getResponseBody().write(bytes);
            troca.close();
        });
        servidor.start();
        return "http://127.0.0.1:" + servidor.getAddress().getPort();
    }

    @Test
    void enviaOsDadosEInterpretaAResposta() throws Exception {
        String url = subir(200, "{\"resposta\":\"Trilha Backend\",\"fontes\":[{\"documento\":\"catalogo-de-trilhas.md\","
                + "\"trecho\":\"Backend...\",\"score\":0.61}],\"degradado\":false,\"modelo\":\"gemini-2.5-flash\"}");

        var r = new IaServiceRecomendadorRag(url, 1000).recomendar(1L, "backend", List.of("Logica"));

        assertEquals("Trilha Backend", r.texto());
        assertEquals("catalogo-de-trilhas.md", r.fontes().get(0).documento());
        assertEquals(0.61, r.fontes().get(0).score());
        assertFalse(r.degradado());
        assertEquals("gemini-2.5-flash", r.modelo());
        assertTrue(corpoRecebido.get().contains("\"interesses\":\"backend\""));
        assertTrue(corpoRecebido.get().contains("\"cursosConcluidos\":[\"Logica\"]"));
    }

    @Test
    void fontesNulasViramListaVazia() throws Exception {
        String url = subir(200, "{\"resposta\":\"So trechos\",\"degradado\":true}");

        var r = new IaServiceRecomendadorRag(url, 1000).recomendar(1L, "x", List.of());

        assertTrue(r.fontes().isEmpty());
        assertTrue(r.degradado());
        assertNull(r.modelo());
    }

    @Test
    void respostaVaziaEhIndisponivel() throws Exception {
        String vazio = subir(200, "");
        var ex = assertThrows(RecomendadorIndisponivelException.class,
                () -> new IaServiceRecomendadorRag(vazio, 1000).recomendar(1L, "x", List.of()));
        assertEquals("ia-service (RAG) respondeu sem texto", ex.getMessage());
    }

    @Test
    void respostaSemTextoEhIndisponivel() throws Exception {
        // degradado presente: no Jackson 3 um boolean primitivo ausente falha a leitura antes da checagem do texto
        String semTexto = subir(200, "{\"fontes\":[],\"degradado\":false}");
        var ex = assertThrows(RecomendadorIndisponivelException.class,
                () -> new IaServiceRecomendadorRag(semTexto, 1000).recomendar(1L, "x", List.of()));
        assertEquals("ia-service (RAG) respondeu sem texto", ex.getMessage());
    }

    @Test
    void erro500OuForaDoArEhIndisponivel() throws Exception {
        String url = subir(500, "{\"detail\":\"erro\"}");
        assertThrows(RecomendadorIndisponivelException.class,
                () -> new IaServiceRecomendadorRag(url, 1000).recomendar(1L, "x", List.of()));

        var fora = new IaServiceRecomendadorRag("http://127.0.0.1:1", 500);
        assertThrows(RecomendadorIndisponivelException.class, () -> fora.recomendar(1L, "x", List.of()));
    }
}
