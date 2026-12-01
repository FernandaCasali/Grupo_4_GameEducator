package org.example.grupo_4_gameeducator.classificacao.internal;

import com.sun.net.httpserver.HttpServer;
import org.example.grupo_4_gameeducator.classificacao.application.ClassificadorIndisponivelException;
import org.example.grupo_4_gameeducator.classificacao.application.ClassificadorPort.Entrada;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/** Contrato do ADAPTER contra um servidor HTTP falso (JDK), sem Docker e sem Python. */
class IaServiceClassificadorTest {

    private HttpServer servidor;
    private final AtomicReference<String> corpoRecebido = new AtomicReference<>();
    private final Entrada entrada = new Entrada(1L, 12, 2, 300, 9.0);

    @AfterEach
    void parar() {
        if (servidor != null) {
            servidor.stop(0);
        }
    }

    private String subir(int status, String corpo) throws Exception {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/classificar", troca -> {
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
    void deveEnviarOsDadosEInterpretarAResposta() throws Exception {
        String url = subir(200, "{\"nivel\":\"AVANCADO\",\"probabilidades\":{\"AVANCADO\":0.91},\"versaoModelo\":\"logreg-1\"}");

        var resultado = new IaServiceClassificador(url, 1000).classificar(entrada);

        assertEquals("AVANCADO", resultado.nivel());
        assertEquals(0.91, resultado.probabilidades().get("AVANCADO"));
        assertEquals("logreg-1", resultado.versaoModelo());
        assertTrue(corpoRecebido.get().contains("\"notaAvaliacao\":9.0"));
        assertTrue(corpoRecebido.get().contains("\"totalCursos\":12"));
    }

    @Test
    void respostaSemCorpoEhTratadaComoIndisponivel() throws Exception {
        String url = subir(200, "");

        assertThrows(ClassificadorIndisponivelException.class,
                () -> new IaServiceClassificador(url, 1000).classificar(entrada));
    }

    @Test
    void respostaSemNivelEhTratadaComoIndisponivel() throws Exception {
        String url = subir(200, "{\"versaoModelo\":\"logreg-1\"}");

        assertThrows(ClassificadorIndisponivelException.class,
                () -> new IaServiceClassificador(url, 1000).classificar(entrada));
    }

    @Test
    void erro500EhTratadoComoIndisponivel() throws Exception {
        String url = subir(500, "{\"detail\":\"erro\"}");

        assertThrows(ClassificadorIndisponivelException.class,
                () -> new IaServiceClassificador(url, 1000).classificar(entrada));
    }

    @Test
    void servicoForaDoArEhTratadoComoIndisponivel() {
        var adapter = new IaServiceClassificador("http://127.0.0.1:1", 500);

        assertThrows(ClassificadorIndisponivelException.class, () -> adapter.classificar(entrada));
    }
}
