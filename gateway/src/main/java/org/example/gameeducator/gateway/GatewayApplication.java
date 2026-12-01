package org.example.gameeducator.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * AF - API Gateway do GameEducator: ponto UNICO de entrada para o front, o k6 e clientes externos.
 * Roteia /api -> Core, /ia -> ia-service, / -> frontend; centraliza CORS, timeout por rota e correlation-id.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
