package org.example.grupo_4_gameeducator.treinamento.internal;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Filas DURAVEIS (sobrevivem a reinicio do broker). Exchange padrao ("") do tipo direct:
 * a routing key e o proprio nome da fila - o mesmo modelo usado na aplicacao de referencia do A4.
 */
@Configuration
public class RabbitConfig {

    public static final String FILA_SOLICITACOES = "ml.treinamento.solicitado";
    public static final String FILA_RESULTADOS = "ml.treinamento.concluido";

    @Bean
    public Queue filaSolicitacoes() {
        return new Queue(FILA_SOLICITACOES, true);
    }

    @Bean
    public Queue filaResultados() {
        return new Queue(FILA_RESULTADOS, true);
    }
}
