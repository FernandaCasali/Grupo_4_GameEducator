package org.example.grupo_4_gameeducator.feedback.internal;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/** Garante a regra "sobe sem chave": o ChatClient so existe com GEMINI_API_KEY. Nenhuma chamada a rede. */
class GeminiSpringAiConfigTest {

    private final ApplicationContextRunner contexto = new ApplicationContextRunner()
            .withUserConfiguration(GeminiSpringAiConfig.class);

    @Test
    void semChaveNaoCriaOChatClient() {
        contexto.run(ctx -> assertThat(ctx).hasNotFailed().doesNotHaveBean(ChatClient.class));
        contexto.withPropertyValues("feedback.ia.api-key=   ")
                .run(ctx -> assertThat(ctx).hasNotFailed().doesNotHaveBean(ChatClient.class));
    }

    @Test
    void comChaveCriaOChatClientDoGemini() {
        contexto.withPropertyValues("feedback.ia.api-key=chave-de-teste", "feedback.ia.modelo=gemini-3.8-flash",
                        "feedback.ia.timeout-ms=2000")
                .run(ctx -> assertThat(ctx).hasNotFailed().hasSingleBean(ChatClient.class));
    }
}
