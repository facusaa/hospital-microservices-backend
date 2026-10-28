package ar.edu.utn.bda.atencion.config;

import ar.edu.utn.bda.common.error.ProblemDetailBuilder;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class ProblemDetailSecurityHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    public ProblemDetailSecurityHandlers(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException ex) throws IOException {
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        escribir(request, response, ProblemDetailBuilder.build(
                HttpStatus.UNAUTHORIZED,
                "no-autenticado",
                "No autenticado",
                "Falta el token Bearer, su firma es inválida o está expirado.",
                request.getRequestURI(),
                "TOKEN_AUSENTE_O_INVALIDO",
                MDC.get("correlationId")));
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException ex) throws IOException {
        escribir(request, response, ProblemDetailBuilder.build(
                HttpStatus.FORBIDDEN,
                "acceso-denegado",
                "Acceso denegado",
                "El rol del usuario no permite ejecutar esta operación.",
                request.getRequestURI(),
                "ROL_INSUFICIENTE",
                MDC.get("correlationId")));
    }

    private void escribir(HttpServletRequest request, HttpServletResponse response, ProblemDetail pd)
            throws IOException {
        response.setStatus(pd.getStatus());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), pd);
    }
}
