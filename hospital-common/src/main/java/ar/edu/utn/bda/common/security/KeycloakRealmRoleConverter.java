package ar.edu.utn.bda.common.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Convierte el claim 'realm_access.roles' del JWT de Keycloak en GrantedAuthorities de Spring Security
 * con el prefijo estándar 'ROLE_'.
 *
 * Mapea sinónimos de dominio (ej. PROFESIONAL &lt;-&gt; MEDICO, OPERADOR &lt;-&gt; ADMINISTRATIVO)
 * para que anotaciones de seguridad como {@code @PreAuthorize("hasRole('MEDICO')")} o
 * {@code @PreAuthorize("hasRole('PROFESIONAL')")} funcionen de manera equivalente en los microservicios.
 */
public class KeycloakRealmRoleConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    @Override
    @SuppressWarnings("unchecked")
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        if (realmAccess == null || !(realmAccess.get("roles") instanceof Collection<?> roles)) {
            return Collections.emptyList();
        }

        Set<GrantedAuthority> authorities = new HashSet<>();
        for (Object r : roles) {
            if (r instanceof String roleStr && !roleStr.isBlank()) {
                String role = roleStr.trim().toUpperCase();
                authorities.add(new SimpleGrantedAuthority("ROLE_" + role));

                // Equivalencias de roles del dominio hospitalario
                if ("PROFESIONAL".equals(role)) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_MEDICO"));
                } else if ("MEDICO".equals(role)) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_PROFESIONAL"));
                } else if ("OPERADOR".equals(role)) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_ADMINISTRATIVO"));
                } else if ("ADMINISTRATIVO".equals(role)) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_OPERADOR"));
                }
            }
        }
        return new ArrayList<>(authorities);
    }
}
