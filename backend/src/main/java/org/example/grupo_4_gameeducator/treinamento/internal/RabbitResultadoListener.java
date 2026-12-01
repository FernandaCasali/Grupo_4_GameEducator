package org.example.grupo_4_gameeducator.treinamento.internal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.grupo_4_gameeducator.treinamento.application.ResultadoTreinamento;
import org.example.grupo_4_gameeducator.treinamento.application.TreinamentoAppService;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * ADAPTER de entrada: consome ml.treinamento.concluido (publicado pelo ml-worker) e atualiza o status.
 * Mensagem invalida e descartada (spring.rabbitmq.listener.simple.default-requeue-rejected=false),
 * para nao ficar voltando para a fila para sempre.
 */
@Component
public class RabbitResultadoListener {

    private final TreinamentoAppService service;
    private final ObjectMapper json = new ObjectMapper();

    public RabbitResultadoListener(TreinamentoAppService service) {
        this.service = service;
    }

    @RabbitListener(queues = RabbitConfig.FILA_RESULTADOS)
    public void receber(Message mensagem) throws IOException {
        JsonNode no = json.readTree(mensagem.getBody());
        service.registrarResultado(new ResultadoTreinamento(
                texto(no, "jobId"), texto(no, "status"), texto(no, "versaoModelo"),
                numero(no, "acuracia"), numero(no, "f1Macro"), texto(no, "mensagem")));
    }

    private static String texto(JsonNode no, String campo) {
        JsonNode valor = no.get(campo);
        return valor == null || valor.isNull() ? null : valor.asText();
    }

    private static Double numero(JsonNode no, String campo) {
        JsonNode valor = no.get(campo);
        return valor == null || valor.isNull() ? null : valor.asDouble();
    }
}
