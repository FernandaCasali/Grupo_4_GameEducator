package org.example.gameeducator.gateway;

import org.springframework.cloud.gateway.server.mvc.common.MvcUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.function.RequestPredicate;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerRequest;
import org.springframework.web.servlet.function.ServerResponse;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.TimeoutException;

import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.removeRequestHeader;
import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.stripPrefix;
import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.uri;
import static org.springframework.cloud.gateway.server.mvc.filter.CircuitBreakerFilterFunctions.circuitBreaker;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;
import static org.springframework.web.servlet.function.RequestPredicates.path;

/**
 * Tabela de rotas do gateway (Java DSL do Spring Cloud Gateway Server WebMVC). A ordem importa: o "/" do
 * front e o ultimo, pega o que sobrou.
 *
 * Toda rota passa por um circuit breaker com TimeLimiter proprio (timeout POR ROTA). Falhou -> /fallback/{rota}:
 * 504 se estourou o tempo, 503 se o servico esta fora ou o circuito abriu. O header Origin e removido antes de
 * repassar: o CORS e respondido SO pelo gateway (senao o Core tambem responderia e o navegador veria 2 cabecalhos).
 */
@Configuration
public class RotasConfig {

    public static final String ROTA_CORE = "core";
    public static final String ROTA_IA = "ia";
    public static final String ROTA_DOCS = "docs";
    public static final String ROTA_FRONTEND = "frontend";

    @Bean
    public RouterFunction<ServerResponse> rotasGameEducator(GatewayProperties props) {
        return rota(ROTA_CORE, path("/api/**"), props.coreUrl(), false)
                .and(rota(ROTA_IA, path("/ia/**"), props.iaUrl(), true))
                .and(rota(ROTA_DOCS, path("/swagger-ui/**").or(path("/swagger-ui.html")).or(path("/v3/api-docs/**")),
                        props.coreUrl(), false))
                .and(route("fallback").GET("/fallback/{rota}", RotasConfig::fallback)
                        .POST("/fallback/{rota}", RotasConfig::fallback)
                        .PUT("/fallback/{rota}", RotasConfig::fallback)
                        .DELETE("/fallback/{rota}", RotasConfig::fallback)
                        .build())
                .and(rota(ROTA_FRONTEND, path("/**").and(path("/actuator/**").negate()), props.frontendUrl(), false));
    }

    private static RouterFunction<ServerResponse> rota(String id, RequestPredicate predicado, String destino,
                                                       boolean removerPrefixo) {
        var builder = route(id).route(predicado, http());
        if (removerPrefixo) {
            builder = builder.before(stripPrefix(1));
        }
        return builder
                .before(uri(destino))
                .before(removeRequestHeader("Origin"))
                .filter(circuitBreaker(id, URI.create("forward:/fallback/" + id)))
                .build();
    }

    /** Resposta do gateway quando o servico de destino nao respondeu (JSON no mesmo formato de erro do Core). */
    static ServerResponse fallback(ServerRequest request) {
        String rota = request.pathVariable("rota");
        Throwable erro = MvcUtils.getAttribute(request, MvcUtils.CIRCUITBREAKER_EXECUTION_EXCEPTION_ATTR);
        boolean timeout = erro instanceof TimeoutException;
        HttpStatus status = timeout ? HttpStatus.GATEWAY_TIMEOUT : HttpStatus.SERVICE_UNAVAILABLE;
        String mensagem = timeout
                ? "o servico '" + rota + "' nao respondeu no tempo limite da rota"
                : "o servico '" + rota + "' esta indisponivel no momento";
        return ServerResponse.status(status).contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("erro", mensagem, "rota", rota));
    }
}
