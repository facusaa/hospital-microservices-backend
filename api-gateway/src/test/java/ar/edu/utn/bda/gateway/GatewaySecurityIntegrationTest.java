package ar.edu.utn.bda.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:9999/dummy-certs"
        })
@AutoConfigureWebTestClient
class GatewaySecurityIntegrationTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockBean
    private ReactiveJwtDecoder reactiveJwtDecoder;

    private Jwt mockJwt(String token, String username, List<String> roles) {
        Jwt jwt = Jwt.withTokenValue(token)
                .header("alg", "RS256")
                .claim("preferred_username", username)
                .claim("realm_access", Map.of("roles", roles))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
        when(reactiveJwtDecoder.decode(token)).thenReturn(Mono.just(jwt));
        return jwt;
    }

    @Test
    void sinTokenRetorna401ProblemDetail() {
        webTestClient.get().uri("/api/atencion/pacientes")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().contentType("application/problem+json")
                .expectBody()
                .jsonPath("$.status").isEqualTo(401)
                .jsonPath("$.title").isEqualTo("No autenticado")
                .jsonPath("$.type").isEqualTo("https://hospital.bda.utn.edu.ar/errores/no-autenticado")
                .jsonPath("$.codigo").isEqualTo("TOKEN_AUSENTE_O_INVALIDO");
    }

    @Test
    void healthActuatorEsPublico() {
        webTestClient.get().uri("/actuator/health")
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void operadorNoPuedeEmitirPrescripcionRetorna403ProblemDetail() {
        mockJwt("token-op", "operador1", List.of("OPERADOR"));

        webTestClient.post().uri("/api/atencion/prescripciones")
                .headers(h -> h.setBearerAuth("token-op"))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"consultaId\": 2, \"medicamentoCodigo\": \"AMOX-500\"}")
                .exchange()
                .expectStatus().isForbidden()
                .expectHeader().contentType("application/problem+json")
                .expectBody()
                .jsonPath("$.status").isEqualTo(403)
                .jsonPath("$.codigo").isEqualTo("ROL_INSUFICIENTE");
    }

    @Test
    void operadorNoPuedeCrearMedicamentoRetorna403ProblemDetail() {
        mockJwt("token-op", "operador1", List.of("OPERADOR"));

        webTestClient.post().uri("/api/farmacia/medicamentos")
                .headers(h -> h.setBearerAuth("token-op"))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"codigoCatalogo\": \"TEST-1\"}")
                .exchange()
                .expectStatus().isForbidden()
                .expectHeader().contentType("application/problem+json")
                .expectBody()
                .jsonPath("$.status").isEqualTo(403)
                .jsonPath("$.codigo").isEqualTo("ROL_INSUFICIENTE");
    }

    @Test
    void farmaceuticoNoPuedeProgramarTurnoRetorna403ProblemDetail() {
        mockJwt("token-farm", "farmaceutico1", List.of("FARMACEUTICO"));

        webTestClient.post().uri("/api/atencion/turnos")
                .headers(h -> h.setBearerAuth("token-farm"))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"pacienteId\": 1}")
                .exchange()
                .expectStatus().isForbidden()
                .expectHeader().contentType("application/problem+json")
                .expectBody()
                .jsonPath("$.status").isEqualTo(403)
                .jsonPath("$.codigo").isEqualTo("ROL_INSUFICIENTE");
    }

    @Test
    void profesionalNoPuedeDispensarRetorna403ProblemDetail() {
        mockJwt("token-prof", "dr.gomez", List.of("PROFESIONAL"));

        webTestClient.post().uri("/api/farmacia/dispensaciones")
                .headers(h -> h.setBearerAuth("token-prof"))
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"prescripcionId\": 1}")
                .exchange()
                .expectStatus().isForbidden()
                .expectHeader().contentType("application/problem+json")
                .expectBody()
                .jsonPath("$.status").isEqualTo(403)
                .jsonPath("$.codigo").isEqualTo("ROL_INSUFICIENTE");
    }
}
