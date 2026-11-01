package ar.edu.utn.bda.common.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakRealmRoleConverterTest {

    private final KeycloakRealmRoleConverter converter = new KeycloakRealmRoleConverter();

    @Test
    void convierteRolesDeKeycloakConPrefijoRole() {
        Jwt jwt = crearJwt(Map.of("roles", List.of("ADMIN", "PROFESIONAL", "MS_FARMACIA")));

        Collection<GrantedAuthority> authorities = converter.convert(jwt);

        List<String> authorityStrings = authorities.stream().map(GrantedAuthority::getAuthority).toList();
        assertThat(authorityStrings).contains(
                "ROLE_ADMIN",
                "ROLE_PROFESIONAL",
                "ROLE_MEDICO", // sinónimo automático
                "ROLE_MS_FARMACIA"
        );
    }

    @Test
    void mapeaSinonimoOperadorYAdministrativo() {
        Jwt jwt = crearJwt(Map.of("roles", List.of("OPERADOR")));

        Collection<GrantedAuthority> authorities = converter.convert(jwt);

        List<String> authorityStrings = authorities.stream().map(GrantedAuthority::getAuthority).toList();
        assertThat(authorityStrings).contains("ROLE_OPERADOR", "ROLE_ADMINISTRATIVO");
    }

    @Test
    void retornaListaVaciaSiNoHayClaimRealmAccess() {
        Jwt jwt = new Jwt(
                "token-raw",
                Instant.now(),
                Instant.now().plusSeconds(300),
                Map.of("alg", "none"),
                Map.of("sub", "user123")
        );

        Collection<GrantedAuthority> authorities = converter.convert(jwt);
        assertThat(authorities).isEmpty();
    }

    private Jwt crearJwt(Map<String, Object> realmAccess) {
        return new Jwt(
                "token-raw",
                Instant.now(),
                Instant.now().plusSeconds(300),
                Map.of("alg", "none"),
                Map.of("sub", "user123", "realm_access", realmAccess)
        );
    }
}
