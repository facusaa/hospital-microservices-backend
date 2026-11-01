package ar.edu.utn.bda.gateway.config;

import ar.edu.utn.bda.common.error.ProblemDetailBuilder;
import ar.edu.utn.bda.common.http.HttpHeadersConstants;
import ar.edu.utn.bda.common.security.KeycloakRealmRoleConverter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.convert.converter.Converter;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.security.web.server.authorization.ServerAccessDeniedHandler;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Configuration
@EnableWebFluxSecurity
public class GWConfig {

    private static final String CORRELATION_HEADER = HttpHeadersConstants.CORRELATION_ID;

    private final ObjectMapper objectMapper;

    public GWConfig(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Bean
    public RouteLocator configurarRutas(
            RouteLocatorBuilder builder,
            @Value("${app.service.atencion.url:http://ms-atencion:8081}") String uriAtencion,
            @Value("${app.service.farmacia.url:http://ms-farmacia:8082}") String uriFarmacia) {
        return builder.routes()
                .route("atencion-service", r -> r
                        .path("/api/atencion/**")
                        .uri(uriAtencion))
                .route("farmacia-service", r -> r
                        .path("/api/farmacia/**")
                        .uri(uriFarmacia))
                .build();
    }

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchanges -> exchanges
                        // Documentación OpenAPI, Swagger y Actuator de monitoreo públicos
                        .pathMatchers("/actuator/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        // El endpoint de cambio de estado de prescripción es exclusivo para comunicación interna M2M
                        .pathMatchers(HttpMethod.PATCH, "/api/atencion/prescripciones/*/estado").hasRole("MS_FARMACIA")
                        // Reglas de acceso por dominio en el Gateway
                        .pathMatchers("/api/atencion/**").hasAnyRole("ADMIN", "OPERADOR", "ADMINISTRATIVO", "PROFESIONAL", "MEDICO", "FARMACEUTICO", "MS_FARMACIA")
                        .pathMatchers("/api/farmacia/**").hasAnyRole("ADMIN", "FARMACEUTICO", "PROFESIONAL", "MEDICO", "MS_ATENCION")
                        .anyExchange().authenticated()
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(problemDetailAuthenticationEntryPoint())
                        .accessDeniedHandler(problemDetailAccessDeniedHandler())
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .authenticationEntryPoint(problemDetailAuthenticationEntryPoint())
                        .accessDeniedHandler(problemDetailAccessDeniedHandler())
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(grantedAuthoritiesExtractor()))
                )
                .build();
    }

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public GlobalFilter correlationIdGlobalFilter() {
        return (exchange, chain) -> {
            String correlationId = exchange.getRequest().getHeaders().getFirst(CORRELATION_HEADER);
            if (correlationId == null || correlationId.isBlank()) {
                correlationId = UUID.randomUUID().toString();
            }
            final String finalCorrelationId = correlationId;
            var requestMutado = exchange.getRequest().mutate()
                    .header(CORRELATION_HEADER, finalCorrelationId)
                    .build();
            exchange.getResponse().getHeaders().set(CORRELATION_HEADER, finalCorrelationId);
            return chain.filter(exchange.mutate().request(requestMutado).build());
        };
    }

    private Converter<Jwt, Mono<AbstractAuthenticationToken>> grantedAuthoritiesExtractor() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakRealmRoleConverter());
        return new ReactiveJwtAuthenticationConverterAdapter(converter);
    }

    private ServerAuthenticationEntryPoint problemDetailAuthenticationEntryPoint() {
        return (exchange, ex) -> {
            ServerHttpResponse response = exchange.getResponse();
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            response.getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
            response.getHeaders().set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");

            String correlationId = exchange.getRequest().getHeaders().getFirst(CORRELATION_HEADER);
            ProblemDetail pd = ProblemDetailBuilder.build(
                    HttpStatus.UNAUTHORIZED,
                    "no-autenticado",
                    "No autenticado",
                    "Falta el token Bearer, su firma es inválida o está expirado.",
                    exchange.getRequest().getPath().value(),
                    "TOKEN_AUSENTE_O_INVALIDO",
                    correlationId
            );

            try {
                byte[] bytes = objectMapper.writeValueAsBytes(pd);
                DataBuffer buffer = response.bufferFactory().wrap(bytes);
                return response.writeWith(Mono.just(buffer));
            } catch (Exception e) {
                return Mono.error(e);
            }
        };
    }

    private ServerAccessDeniedHandler problemDetailAccessDeniedHandler() {
        return (exchange, denied) -> {
            ServerHttpResponse response = exchange.getResponse();
            response.setStatusCode(HttpStatus.FORBIDDEN);
            response.getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);

            String correlationId = exchange.getRequest().getHeaders().getFirst(CORRELATION_HEADER);
            ProblemDetail pd = ProblemDetailBuilder.build(
                    HttpStatus.FORBIDDEN,
                    "acceso-denegado",
                    "Acceso denegado",
                    "El rol del usuario no permite ejecutar esta operación.",
                    exchange.getRequest().getPath().value(),
                    "ROL_INSUFICIENTE",
                    correlationId
            );

            try {
                byte[] bytes = objectMapper.writeValueAsBytes(pd);
                DataBuffer buffer = response.bufferFactory().wrap(bytes);
                return response.writeWith(Mono.just(buffer));
            } catch (Exception e) {
                return Mono.error(e);
            }
        };
    }
}
