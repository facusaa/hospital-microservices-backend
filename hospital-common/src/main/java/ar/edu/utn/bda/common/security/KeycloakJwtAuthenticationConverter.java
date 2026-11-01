package ar.edu.utn.bda.common.security;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

/**
 * Converter preconfigurado para Spring Security OAuth2 Resource Server.
 * Configura automáticamente {@link KeycloakRealmRoleConverter} como extractor de authorities.
 */
public class KeycloakJwtAuthenticationConverter extends JwtAuthenticationConverter {

    public KeycloakJwtAuthenticationConverter() {
        setJwtGrantedAuthoritiesConverter(new KeycloakRealmRoleConverter());
    }
}
