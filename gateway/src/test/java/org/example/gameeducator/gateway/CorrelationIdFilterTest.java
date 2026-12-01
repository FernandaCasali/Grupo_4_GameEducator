package org.example.gameeducator.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class CorrelationIdFilterTest {

    private HttpServletRequest filtrar(MockHttpServletRequest pedido, MockHttpServletResponse resposta) throws Exception {
        AtomicReference<HttpServletRequest> repassado = new AtomicReference<>();
        new CorrelationIdFilter().doFilter(pedido, resposta, new MockFilterChain() {
            @Override
            public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res) {
                repassado.set((HttpServletRequest) req);
            }
        });
        return repassado.get();
    }

    @Test
    void geraUmIdQuandoOClienteNaoMandaOuMandaEmBranco() throws Exception {
        for (String recebido : new String[]{null, "  "}) {
            var pedido = new MockHttpServletRequest("GET", "/api/alunos");
            if (recebido != null) {
                pedido.addHeader(CorrelationIdFilter.HEADER, recebido);
            }
            var resposta = new MockHttpServletResponse();

            HttpServletRequest repassado = filtrar(pedido, resposta);

            String id = resposta.getHeader(CorrelationIdFilter.HEADER);
            assertNotNull(id);
            assertFalse(id.isBlank());
            assertEquals(id, repassado.getHeader(CorrelationIdFilter.HEADER));
        }
    }

    @Test
    void requisicaoRepassadaTemOHeaderUmaVezEMantemOsOutros() throws Exception {
        var pedido = new MockHttpServletRequest("GET", "/api/alunos");
        pedido.addHeader("x-correlation-id", "id-do-cliente");
        pedido.addHeader("Accept", "application/json");

        HttpServletRequest repassado = filtrar(pedido, new MockHttpServletResponse());

        assertEquals("id-do-cliente", repassado.getHeader("X-Correlation-Id"));
        assertEquals(List.of("id-do-cliente"), Collections.list(repassado.getHeaders("x-correlation-id")));
        assertEquals("application/json", repassado.getHeader("Accept"));
        assertEquals(List.of("application/json"), Collections.list(repassado.getHeaders("Accept")));
        List<String> nomes = Collections.list(repassado.getHeaderNames());
        assertEquals(1, nomes.stream().filter(CorrelationIdFilter.HEADER::equalsIgnoreCase).count());
        assertTrue(nomes.contains("Accept"));
    }

    @Test
    void rotaSemTimeoutConfiguradoUsaOPadrao() {
        var props = new GatewayProperties("c", "i", "f", Map.of("core", Duration.ofSeconds(35)), List.of("*"));

        assertEquals(Duration.ofSeconds(35), props.timeoutDe("core"));
        assertEquals(GatewayProperties.TIMEOUT_PADRAO, props.timeoutDe("outra"));
    }
}
