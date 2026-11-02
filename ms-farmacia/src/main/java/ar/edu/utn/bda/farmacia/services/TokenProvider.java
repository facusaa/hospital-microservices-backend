package ar.edu.utn.bda.farmacia.services;

import ar.edu.utn.bda.farmacia.services.ServicioNoDisponibleException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Instant;

/** Obtiene (y cachea) el token tÃ©cnico MS_FARMACIA vÃ­a OAuth2 client_credentials contra Keycloak. */
@Component
public class TokenProvider {
    private final RestClient rest;
    private final String tokenUri;
    private final String clientId;
    private final String clientSecret;

    private volatile String token;
    private volatile Instant expira = Instant.EPOCH;

    public TokenProvider(@Qualifier("tokenRestClient") RestClient rest,
                         @Value("${app.oauth2.token-uri}") String tokenUri,
                         @Value("${app.oauth2.client-id}") String clientId,
                         @Value("${app.oauth2.client-secret}") String clientSecret) {
        this.rest = rest;
        this.tokenUri = tokenUri;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public String getToken() {
        if (token == null || Instant.now().isAfter(expira.minusSeconds(30))) {
            renovar();
        }
        return token;
    }

    private synchronized void renovar() {
        if (token != null && Instant.now().isBefore(expira.minusSeconds(30))) return;
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        try {
            JsonNode resp = rest.post().uri(tokenUri)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(JsonNode.class);
            if (resp == null || !resp.hasNonNull("access_token")) {
                throw new ServicioNoDisponibleException("Keycloak no devolviÃ³ un access_token");
            }
            this.token = resp.get("access_token").asText();
            this.expira = Instant.now().plusSeconds(resp.path("expires_in").asLong(60));
        } catch (RestClientException e) {
            throw new ServicioNoDisponibleException("No se pudo obtener el token tÃ©cnico de Keycloak: " + e.getMessage(), e);
        }
    }
}
