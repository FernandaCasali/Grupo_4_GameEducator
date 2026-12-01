package org.example.gameeducator.gateway;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

/** Servico de destino FALSO (servidor HTTP do JDK): responde quem ele e e guarda a ultima requisicao. */
final class ServicoFalso {

    private final HttpServer servidor;
    final AtomicReference<String> ultimoPath = new AtomicReference<>();
    final AtomicReference<Headers> ultimosHeaders = new AtomicReference<>();

    ServicoFalso(String nome) {
        try {
            servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        servidor.createContext("/", troca -> {
            ultimoPath.set(troca.getRequestURI().toString());
            ultimosHeaders.set(troca.getRequestHeaders());
            if (troca.getRequestURI().getPath().endsWith("/lento")) {
                dormir();
            }
            byte[] corpo = ("{\"servico\":\"" + nome + "\",\"path\":\"" + troca.getRequestURI().getPath() + "\"}")
                    .getBytes(StandardCharsets.UTF_8);
            troca.getResponseHeaders().add("Content-Type", "application/json");
            troca.sendResponseHeaders(200, corpo.length);
            troca.getResponseBody().write(corpo);
            troca.close();
        });
        servidor.setExecutor(java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor());
        servidor.start();
    }

    private static void dormir() {
        try {
            Thread.sleep(2_000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    String url() {
        return "http://127.0.0.1:" + servidor.getAddress().getPort();
    }
}
