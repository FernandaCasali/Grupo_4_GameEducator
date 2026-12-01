package org.example.grupo_4_gameeducator.feedback.internal;

import org.example.grupo_4_gameeducator.feedback.application.GeradorTextoIndisponivelException;
import org.example.grupo_4_gameeducator.feedback.application.GeradorTextoPort;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.stereotype.Component;

/**
 * ADAPTER da porta {@link GeradorTextoPort} com o ChatClient do Spring AI.
 * O ChatClient so existe quando ha GEMINI_API_KEY ({@link GeminiSpringAiConfig}); sem ele, qualquer chamada
 * vira {@link GeradorTextoIndisponivelException} e o servico responde por regra.
 */
@Component
public class SpringAiGeradorTexto implements GeradorTextoPort {

    private final ObjectProvider<ChatClient> chatClient;
    private final String modelo;

    public SpringAiGeradorTexto(ObjectProvider<ChatClient> chatClient,
                                @Value("${feedback.ia.modelo:gemini-3.8-flash}") String modelo) {
        this.chatClient = chatClient;
        this.modelo = modelo;
    }

    @Override
    public String gerar(String prompt) {
        ChatClient cliente = chatClient.getIfAvailable();
        if (cliente == null) {
            throw new GeradorTextoIndisponivelException("LLM nao configurado (sem GEMINI_API_KEY)", null);
        }
        String texto;
        try {
            texto = cliente.prompt().user(prompt).call().content();
        } catch (RuntimeException ex) {
            // 404 (modelo descontinuado), 503 (provedor sobrecarregado), timeout, rede...
            // a causa mais interna traz o motivo real (o Spring AI so diz "Failed to generate content")
            throw new GeradorTextoIndisponivelException(
                    "LLM indisponivel: " + NestedExceptionUtils.getMostSpecificCause(ex).getMessage(), ex);
        }
        if (texto == null || texto.isBlank()) {
            throw new GeradorTextoIndisponivelException("LLM respondeu sem texto", null);
        }
        return texto.strip();
    }

    @Override
    public String modelo() {
        return modelo;
    }
}
