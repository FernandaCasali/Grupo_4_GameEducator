package org.example.gameeducator.gateway;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.UUID;

/**
 * Correlation-id + log de acesso. Reaproveita o X-Correlation-Id do cliente ou gera um novo, repassa para o
 * servico de destino (mesmo id nos logs do gateway e do servico) e devolve na resposta.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Correlation-Id";
    public static final String MDC_CHAVE = "correlationId";

    private static final Logger log = LoggerFactory.getLogger(CorrelationIdFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String recebido = request.getHeader(HEADER);
        String id = recebido == null || recebido.isBlank() ? UUID.randomUUID().toString() : recebido;
        response.setHeader(HEADER, id);
        MDC.put(MDC_CHAVE, id);
        long inicio = System.nanoTime();
        try {
            chain.doFilter(new ComCorrelationId(request, id), response);
        } finally {
            log.info("{} {} -> {} em {} ms [correlationId={}]", request.getMethod(), request.getRequestURI(),
                    response.getStatus(), (System.nanoTime() - inicio) / 1_000_000, id);
            MDC.remove(MDC_CHAVE);
        }
    }

    /** Requisicao com o header de correlacao garantido (o proxy do gateway copia os headers daqui). */
    static final class ComCorrelationId extends HttpServletRequestWrapper {

        private final String id;

        ComCorrelationId(HttpServletRequest request, String id) {
            super(request);
            this.id = id;
        }

        @Override
        public String getHeader(String nome) {
            return HEADER.equalsIgnoreCase(nome) ? id : super.getHeader(nome);
        }

        @Override
        public Enumeration<String> getHeaders(String nome) {
            return HEADER.equalsIgnoreCase(nome) ? Collections.enumeration(List.of(id)) : super.getHeaders(nome);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            List<String> nomes = new ArrayList<>(Collections.list(super.getHeaderNames()));
            nomes.removeIf(HEADER::equalsIgnoreCase);
            nomes.add(HEADER);
            return Collections.enumeration(nomes);
        }
    }
}
