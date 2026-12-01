package org.example.gameeducator.gateway;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Configuracao do gateway (application.properties / variaveis de ambiente do docker compose).
 *
 * @param coreUrl     Core Spring Boot (rotas /api, Swagger)
 * @param iaUrl       ia-service FastAPI (rota /ia, sem o prefixo)
 * @param frontendUrl front Vue servido pelo nginx (rota /)
 * @param timeouts    timeout POR ROTA (chave = id da rota: core, ia, docs, frontend)
 * @param origens     origens liberadas no CORS (centralizado aqui)
 */
@ConfigurationProperties("gateway")
public record GatewayProperties(String coreUrl, String iaUrl, String frontendUrl,
                                Map<String, Duration> timeouts, List<String> origens) {

    /** Rota sem timeout configurado usa este valor. */
    public static final Duration TIMEOUT_PADRAO = Duration.ofSeconds(10);

    public Duration timeoutDe(String rota) {
        return timeouts.getOrDefault(rota, TIMEOUT_PADRAO);
    }
}
