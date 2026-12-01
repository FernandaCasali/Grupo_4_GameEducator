package org.example.grupo_4_gameeducator.treinamento.internal;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.grupo_4_gameeducator.treinamento.application.FilaIndisponivelException;
import org.example.grupo_4_gameeducator.treinamento.application.FilaTreinamentoPort;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

/** ADAPTER de saida: publica {"jobId","seed"} na fila duravel, com mensagem PERSISTENTE. */
@Component
public class RabbitTreinamentoPublisher implements FilaTreinamentoPort {

    private final RabbitTemplate rabbit;
    private final ObjectMapper json = new ObjectMapper();

    public RabbitTreinamentoPublisher(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    @Override
    public void publicar(String jobId, int seed) {
        try {
            byte[] corpo = json.writeValueAsBytes(Map.of("jobId", jobId, "seed", seed));
            Message mensagem = MessageBuilder.withBody(corpo)
                    .setContentType("application/json")
                    .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                    .build();
            rabbit.send("", RabbitConfig.FILA_SOLICITACOES, mensagem);
        } catch (AmqpException | JsonProcessingException ex) {
            throw new FilaIndisponivelException(ex.getMessage(), ex);
        }
    }
}
