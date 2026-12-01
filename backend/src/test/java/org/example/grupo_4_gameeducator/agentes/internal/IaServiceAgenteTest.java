package org.example.grupo_4_gameeducator.agentes.internal;

import com.sun.net.httpserver.HttpServer;
import org.example.grupo_4_gameeducator.agentes.application.AgenteIndisponivelException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/** Contrato do ADAPTER do agente contra um servidor HTTP falso (JDK). */
class IaServiceAgenteTest {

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
        servidor.createContext("/agente/orientar", troca -> {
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
    void enviaOPedidoEResumeOsPassos() throws Exception {
        String url = subir(200, "{\"alunoId\":1,\"plano\":\"Plano X\",\"passos\":[{\"ferramenta\":\"contexto\","
                + "\"resumo\":\"10 cursos\"}],\"degradado\":false}");

        var r = new IaServiceAgente(url, 1000).orientar(1L, "backend", 7.5);

        assertEquals("Plano X", r.plano());
        assertEquals(List.of("contexto: 10 cursos"), r.passos());
        assertFalse(r.degradado());
        assertTrue(corpoRecebido.get().contains("\"objetivo\":\"backend\""));
        assertTrue(corpoRecebido.get().contains("\"notaAvaliacao\":7.5"));
    }

    @Test
    void passosNulosViramListaVazia() throws Exception {
        String url = subir(200, "{\"plano\":\"Plano basico\",\"degradado\":true}");

        var r = new IaServiceAgente(url, 1000).orientar(1L, "x", 5.0);

        assertTrue(r.passos().isEmpty());
        assertTrue(r.degradado());
    }

    @Test
    void respostaVaziaEhIndisponivel() throws Exception {
        String vazio = subir(200, "");
        var ex = assertThrows(AgenteIndisponivelException.class,
                () -> new IaServiceAgente(vazio, 1000).orientar(1L, "x", 5.0));
        assertEquals("agente respondeu sem plano", ex.getMessage());
    }

    @Test
    void respostaSemPlanoEhIndisponivel() throws Exception {
        // degradado presente: no Jackson 3 um boolean primitivo ausente falha a leitura antes da checagem do plano
        String semPlano = subir(200, "{\"passos\":[],\"degradado\":false}");
        var ex = assertThrows(AgenteIndisponivelException.class,
                () -> new IaServiceAgente(semPlano, 1000).orientar(1L, "x", 5.0));
        assertEquals("agente respondeu sem plano", ex.getMessage());
    }

    @Test
    void erroDoAgenteOuForaDoArEhIndisponivel() throws Exception {
        String url = subir(403, "{\"detail\":\"sem consentimento\"}");
        assertThrows(AgenteIndisponivelException.class, () -> new IaServiceAgente(url, 1000).orientar(1L, "x", 5.0));

        var fora = new IaServiceAgente("http://127.0.0.1:1", 500);
        assertThrows(AgenteIndisponivelException.class, () -> fora.orientar(1L, "x", 5.0));
    }
}
