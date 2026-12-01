package org.example.grupo_4_gameeducator.feedback.internal;

import com.google.genai.Client;
import com.google.genai.types.HttpOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;

/**
 * Monta o ChatClient do Spring AI com o Google Gemini (integracao oficial spring-ai-google-genai).
 * So e ativado com GEMINI_API_KEY preenchida: a autoconfiguracao padrao do Spring AI exige a chave na subida,
 * e o Core precisa subir sem ela (testes, Jenkins, docker compose sem .env).
 */
@Configuration
@ConditionalOnExpression("!'${feedback.ia.api-key:}'.isBlank()")
public class GeminiSpringAiConfig {

    @Bean
    public ChatClient feedbackChatClient(@Value("${feedback.ia.api-key}") String apiKey,
                                         @Value("${feedback.ia.modelo:gemini-3.8-flash}") String modelo,
                                         @Value("${feedback.ia.timeout-ms:20000}") int timeoutMs) {
        Client cliente = Client.builder()
                .apiKey(apiKey)
                .httpOptions(HttpOptions.builder().timeout(timeoutMs).build())
                .build();
        GoogleGenAiChatModel chatModel = GoogleGenAiChatModel.builder()
                .genAiClient(cliente)
                .options(GoogleGenAiChatOptions.builder().model(modelo).build())
                // sem novas tentativas: com 503/timeout o usuario recebe logo o feedback por regra
                .retryTemplate(new RetryTemplate(RetryPolicy.withMaxRetries(0)))
                .build();
        return ChatClient.create(chatModel);
    }
}
