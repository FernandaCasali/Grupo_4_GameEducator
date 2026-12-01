package org.example.gameeducator.gateway;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigBuilder;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executors;

/**
 * Timeout POR ROTA: cada rota tem um circuit breaker com o mesmo id e um TimeLimiter com o tempo de
 * gateway.timeouts.{rota}. As chamadas rodam em threads virtuais (sem limite de pool sob carga do k6).
 */
@Configuration
public class ResilienciaConfig {

    @Bean
    public Customizer<Resilience4JCircuitBreakerFactory> timeoutPorRota(GatewayProperties props) {
        return factory -> {
            factory.configureExecutorService(Executors.newVirtualThreadPerTaskExecutor());
            factory.configureDefault(rota -> new Resilience4JConfigBuilder(rota)
                    .timeLimiterConfig(TimeLimiterConfig.custom().timeoutDuration(props.timeoutDe(rota)).build())
                    .circuitBreakerConfig(CircuitBreakerConfig.ofDefaults())
                    .build());
        };
    }
}
