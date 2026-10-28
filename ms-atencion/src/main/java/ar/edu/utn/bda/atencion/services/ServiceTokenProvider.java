package ar.edu.utn.bda.atencion.services;

import ar.edu.utn.bda.atencion.config.AppProperties;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;

@Component
public class ServiceTokenProvider {

    private static final long MARGEN_SEGUNDOS = 30;

    private final RestClient restClient;
    private final AppProperties props;
    private final Clock clock;

    private String token;
    private Instant vencimiento = Instant.EPOCH;

    public ServiceTokenProvider(RestClient restClient, AppProperties props, Clock clock) {
        this.restClient = restClient;
        this.props = props;
        this.clock = clock;
    }

    public synchronized String obtenerToken() {
        Instant ahora = Instant.now(clock);
        if (token != null && ahora.isBefore(vencimiento.minusSeconds(MARGEN_SEGUNDOS))) {
            return token;
        }

        if (props.oauth2() == null || props.oauth2().tokenUri() == null) {
            return "dev-mock-token";
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", props.oauth2().clientId());
        form.add("client_secret", props.oauth2().clientSecret());

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> respuesta = restClient.post()
                    .uri(props.oauth2().tokenUri())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Map.class);

            if (respuesta == null || !(respuesta.get("access_token") instanceof String accessToken)) {
                throw new TokenNoDisponibleException("Keycloak no devolvió un access_token.", null);
            }

            long expiresIn = respuesta.get("expires_in") instanceof Number n ? n.longValue() : 60L;
            this.token = accessToken;
            this.vencimiento = ahora.plusSeconds(expiresIn);
            return accessToken;
        } catch (RestClientException e) {
            throw new TokenNoDisponibleException("No se pudo obtener el token técnico: " + e.getMessage(), e);
        }
    }

    public static class TokenNoDisponibleException extends RuntimeException {
        public TokenNoDisponibleException(String mensaje, Throwable causa) {
            super(mensaje, causa);
        }
    }
}
