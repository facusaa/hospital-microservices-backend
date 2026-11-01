package ar.edu.utn.bda.gateway;

import ar.edu.utn.bda.common.http.HttpHeadersConstants;
import ar.edu.utn.bda.gateway.config.GWConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class CorrelationIdGlobalFilterTest {

    private GlobalFilter filter;

    @BeforeEach
    void setUp() {
        GWConfig config = new GWConfig(new ObjectMapper());
        filter = config.correlationIdGlobalFilter();
    }

    @Test
    void generaNuevoCorrelationIdSiNoVieneEnRequest() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/atencion/pacientes").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicReference<String> downstreamHeader = new AtomicReference<>();
        GatewayFilterChain chain = mutatedExchange -> {
            downstreamHeader.set(mutatedExchange.getRequest().getHeaders().getFirst(HttpHeadersConstants.CORRELATION_ID));
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        // Verifica que se inyectó en el request mutado downstream
        assertThat(downstreamHeader.get()).isNotNull().isNotBlank();

        // Verifica que se inyectó en la respuesta al cliente
        String responseHeader = exchange.getResponse().getHeaders().getFirst(HttpHeadersConstants.CORRELATION_ID);
        assertThat(responseHeader).isEqualTo(downstreamHeader.get());
    }

    @Test
    void propagaCorrelationIdExistente() {
        String existingId = "custom-correlation-12345";
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/farmacia/medicamentos")
                .header(HttpHeadersConstants.CORRELATION_ID, existingId)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicReference<String> downstreamHeader = new AtomicReference<>();
        GatewayFilterChain chain = mutatedExchange -> {
            downstreamHeader.set(mutatedExchange.getRequest().getHeaders().getFirst(HttpHeadersConstants.CORRELATION_ID));
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        assertThat(downstreamHeader.get()).isEqualTo(existingId);
        String responseHeader = exchange.getResponse().getHeaders().getFirst(HttpHeadersConstants.CORRELATION_ID);
        assertThat(responseHeader).isEqualTo(existingId);
    }
}
