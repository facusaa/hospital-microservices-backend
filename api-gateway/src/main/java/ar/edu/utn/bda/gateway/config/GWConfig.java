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
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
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
    private static final String AUTHENTICATED_USER_HEADER = HttpHeadersConstants.AUTHENTICATED_USER;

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

                        // Reglas RBAC de ms-atencion (centralizadas en el API Gateway)
                        .pathMatchers(HttpMethod.POST, "/api/atencion/pacientes").hasAnyRole("OPERADOR", "ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/atencion/pacientes/**").hasAnyRole("OPERADOR", "PROFESIONAL", "ADMIN")
                        .pathMatchers(HttpMethod.POST, "/api/atencion/profesionales").hasAnyRole("OPERADOR", "ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/atencion/profesionales/**").hasAnyRole("OPERADOR", "PROFESIONAL", "ADMIN")
                        .pathMatchers(HttpMethod.POST, "/api/atencion/turnos").hasAnyRole("OPERADOR", "ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/atencion/turnos/**").hasAnyRole("OPERADOR", "PROFESIONAL", "ADMIN")
                        .pathMatchers(HttpMethod.PATCH, "/api/atencion/turnos/*/estado").hasAnyRole("OPERADOR", "PROFESIONAL", "ADMIN")
                        .pathMatchers(HttpMethod.POST, "/api/atencion/consultas").hasRole("PROFESIONAL")
                        .pathMatchers(HttpMethod.GET, "/api/atencion/consultas/**").hasAnyRole("PROFESIONAL", "ADMIN")
                        .pathMatchers(HttpMethod.POST, "/api/atencion/prescripciones").hasRole("PROFESIONAL")
                        .pathMatchers(HttpMethod.GET, "/api/atencion/prescripciones/**").hasAnyRole("PROFESIONAL", "FARMACEUTICO", "ADMIN", "MS_FARMACIA")
                        .pathMatchers(HttpMethod.PATCH, "/api/atencion/prescripciones/*/anular").hasAnyRole("PROFESIONAL", "ADMIN")
                        .pathMatchers(HttpMethod.PATCH, "/api/atencion/prescripciones/*/estado").hasRole("MS_FARMACIA")
                        .pathMatchers("/api/atencion/**").hasAnyRole("ADMIN", "OPERADOR", "PROFESIONAL", "FARMACEUTICO", "MS_FARMACIA")

                        // Reglas RBAC de ms-farmacia (centralizadas en el API Gateway)
                        .pathMatchers(HttpMethod.POST, "/api/farmacia/medicamentos").hasAnyRole("FARMACEUTICO", "ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/farmacia/medicamentos").hasAnyRole("FARMACEUTICO", "ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/farmacia/medicamentos/*/aptitud").hasAnyRole("PROFESIONAL", "FARMACEUTICO", "ADMIN", "MS_ATENCION")
                        .pathMatchers(HttpMethod.POST, "/api/farmacia/medicamentos/*/alertas").hasAnyRole("FARMACEUTICO", "ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/farmacia/medicamentos/*/alertas").hasAnyRole("FARMACEUTICO", "ADMIN")
                        .pathMatchers(HttpMethod.POST, "/api/farmacia/lotes").hasAnyRole("FARMACEUTICO", "ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/farmacia/inventario").hasAnyRole("FARMACEUTICO", "ADMIN")
                        .pathMatchers(HttpMethod.POST, "/api/farmacia/dispensaciones").hasRole("FARMACEUTICO")
                        .pathMatchers(HttpMethod.GET, "/api/farmacia/dispensaciones/**").hasAnyRole("FARMACEUTICO", "ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/farmacia/auditoria").hasAnyRole("ADMIN", "FARMACEUTICO")
                        .pathMatchers("/api/farmacia/**").hasAnyRole("ADMIN", "FARMACEUTICO", "PROFESIONAL", "MS_ATENCION")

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

    /**
     * Extrae el usuario autenticado (preferred_username) del JWT validado en el Gateway
     * y lo propaga hacia los microservicios en un header HTTP plano (X-Authenticated-User),
     * eliminando la necesidad de manejar JWT dentro de ms-atencion y ms-farmacia.
     */
    @Bean
    @Order(Ordered.LOWEST_PRECEDENCE - 10)
    public GlobalFilter authenticatedUserHeaderGlobalFilter() {
        return (exchange, chain) -> ReactiveSecurityContextHolder.getContext()
                .map(SecurityContext::getAuthentication)
                .filter(JwtAuthenticationToken.class::isInstance)
                .cast(JwtAuthenticationToken.class)
                .map(jwtAuth -> {
                    String preferredUsername = jwtAuth.getToken().getClaimAsString("preferred_username");
                    return (preferredUsername != null && !preferredUsername.isBlank())
                            ? preferredUsername
                            : jwtAuth.getName();
                })
                .defaultIfEmpty("")
                .flatMap(username -> {
                    ServerHttpRequest mutated = exchange.getRequest().mutate()
                            .headers(headers -> {
                                headers.remove(AUTHENTICATED_USER_HEADER);
                                if (!username.isBlank()) {
                                    headers.set(AUTHENTICATED_USER_HEADER, username);
                                }
                            })
                            .build();
                    return chain.filter(exchange.mutate().request(mutated).build());
                });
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
