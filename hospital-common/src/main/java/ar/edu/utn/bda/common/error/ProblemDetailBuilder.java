package ar.edu.utn.bda.common.error;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import java.net.URI;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Construye respuestas RFC 7807 uniformes (seccion 8.4 y catalogo 8.4.1 de la especificacion):
 * type, title, status, detail, instance y las extensiones timestamp, correlationId y codigo.
 */
public final class ProblemDetailBuilder {

    public static final String TYPE_BASE = "https://hospital.bda.utn.edu.ar/errores/";

    private ProblemDetailBuilder() {
    }

    public static ProblemDetail build(HttpStatus status, String tipo, String title, String detail,
                                      String instance, String codigo, String correlationId) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setType(URI.create(TYPE_BASE + tipo));
        pd.setTitle(title);
        if (instance != null) {
            pd.setInstance(URI.create(instance));
        }
        pd.setProperty("timestamp", Instant.now().truncatedTo(ChronoUnit.SECONDS).toString());
        if (correlationId != null) {
            pd.setProperty("correlationId", correlationId);
        }
        if (codigo != null) {
            pd.setProperty("codigo", codigo);
        }
        return pd;
    }
}
