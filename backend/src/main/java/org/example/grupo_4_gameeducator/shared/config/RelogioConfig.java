package org.example.grupo_4_gameeducator.shared.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** Relogio unico da aplicacao (UTC). Nos testes, um Clock.fixed deixa as datas previsiveis. */
@Configuration
public class RelogioConfig {

    @Bean
    public Clock relogio() {
        return Clock.systemUTC();
    }
}
