package org.example.grupo_4_gameeducator.treinamento.internal;

import org.example.grupo_4_gameeducator.treinamento.application.ResultadoTreinamento;
import org.example.grupo_4_gameeducator.treinamento.application.TreinamentoAppService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RabbitResultadoListenerTest {

    private final TreinamentoAppService service = mock(TreinamentoAppService.class);
    private final RabbitResultadoListener listener = new RabbitResultadoListener(service);

    private static Message msg(String json) {
        return new Message(json.getBytes(StandardCharsets.UTF_8), new MessageProperties());
    }

    private ResultadoTreinamento recebido() {
        ArgumentCaptor<ResultadoTreinamento> captor = ArgumentCaptor.forClass(ResultadoTreinamento.class);
        verify(service).registrarResultado(captor.capture());
        return captor.getValue();
    }

    @Test
    void converteAMensagemDoWorker() throws IOException {
        listener.receber(msg("{\"jobId\":\"j1\",\"status\":\"CONCLUIDO\",\"versaoModelo\":\"logreg-1\","
                + "\"acuracia\":0.9,\"f1Macro\":0.88,\"mensagem\":\"ok\"}"));

        assertEquals(new ResultadoTreinamento("j1", "CONCLUIDO", "logreg-1", 0.9, 0.88, "ok"), recebido());
    }

    @Test
    void camposNulosOuAusentesViramNull() throws IOException {
        listener.receber(msg("{\"jobId\":\"j1\",\"status\":\"FALHOU\",\"versaoModelo\":null,\"acuracia\":null}"));

        assertEquals(new ResultadoTreinamento("j1", "FALHOU", null, null, null, null), recebido());
    }

    @Test
    void jsonInvalidoLancaErroENaoRegistra() {
        assertThrows(IOException.class, () -> listener.receber(msg("isso nao e json")));
        verifyNoInteractions(service);
    }
}
