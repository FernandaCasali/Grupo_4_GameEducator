package org.example.grupo_4_gameeducator.treinamento.internal;

import org.example.grupo_4_gameeducator.treinamento.application.FilaIndisponivelException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.net.ConnectException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** RNF02: a mensagem vai para a fila duravel, como JSON e PERSISTENTE (sobrevive a reinicio do broker). */
class RabbitTreinamentoPublisherTest {

    private final RabbitTemplate rabbit = mock(RabbitTemplate.class);

    @Test
    void publicaJsonPersistenteNaFilaDeSolicitacoes() {
        new RabbitTreinamentoPublisher(rabbit).publicar("job-1", 42);

        ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
        verify(rabbit).send(eq(""), eq(RabbitConfig.FILA_SOLICITACOES), captor.capture());
        Message m = captor.getValue();
        String corpo = new String(m.getBody(), StandardCharsets.UTF_8);
        assertTrue(corpo.contains("\"jobId\":\"job-1\""));
        assertTrue(corpo.contains("\"seed\":42"));
        assertEquals("application/json", m.getMessageProperties().getContentType());
        assertEquals(MessageDeliveryMode.PERSISTENT, m.getMessageProperties().getDeliveryMode());
    }

    @Test
    void brokerForaDoArViraFilaIndisponivel() {
        doThrow(new AmqpConnectException(new ConnectException("refused")))
                .when(rabbit).send(any(String.class), any(String.class), any(Message.class));

        var publisher = new RabbitTreinamentoPublisher(rabbit);

        assertThrows(FilaIndisponivelException.class, () -> publisher.publicar("job-1", 42));
    }

    @Test
    void filasSaoDuraveis() {
        var config = new RabbitConfig();

        assertTrue(config.filaSolicitacoes().isDurable());
        assertEquals(RabbitConfig.FILA_RESULTADOS, config.filaResultados().getName());
        assertTrue(config.filaResultados().isDurable());
    }
}
