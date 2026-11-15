package ar.edu.utn.bda.farmacia.services;

import ar.edu.utn.bda.common.http.HttpHeadersConstants;
import ar.edu.utn.bda.farmacia.dto.ActualizarEstadoRequest;
import ar.edu.utn.bda.farmacia.dto.PrescripcionRemota;
import ar.edu.utn.bda.farmacia.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.bda.farmacia.exceptions.RespuestaRemotaException;
import ar.edu.utn.bda.farmacia.exceptions.ServicioNoDisponibleException;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Cliente de ms-atencion. Propaga X-Correlation-ID en la comunicación interna. */
@Component
public class AtencionClient {
    public static final String CORRELATION_HEADER = HttpHeadersConstants.CORRELATION_ID;

    private final RestClient rest;

    public AtencionClient(@Qualifier("atencionRestClient") RestClient rest) {
        this.rest = rest;
    }

    /** GET /api/atencion/prescripciones/{id}. 404 -> RecursoNoEncontrado; cualquier otra falla -> ServicioNoDisponible (503). */
    public PrescripcionRemota obtenerPrescripcion(Long id) {
        try {
            PrescripcionRemota p = rest.get()
                    .uri("/api/atencion/prescripciones/{id}", id)
                    .headers(this::cabeceras)
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange((req, res) -> {
                        int s = res.getStatusCode().value();
                        if (s == 200) return res.bodyTo(PrescripcionRemota.class);
                        if (s == 404) throw new RecursoNoEncontradoException("La prescripción " + id + " no existe en ms-atencion");
                        throw new ServicioNoDisponibleException(
                                "ms-atencion respondió HTTP " + s + " al consultar la prescripción " + id);
                    });
            if (p == null) throw new ServicioNoDisponibleException("ms-atencion devolvió una respuesta vacía");
            return p;
        } catch (RestClientException e) {
            throw new ServicioNoDisponibleException("No se pudo contactar a ms-atencion: " + e.getMessage(), e);
        }
    }

    /**
     * PATCH /api/atencion/prescripciones/{id}/estado (idempotente en el servidor).
     * 2xx -> ok; 400/404/409 -> RespuestaRemotaException (definitivo); resto -> ServicioNoDisponible (reintentable).
     */
    public void actualizarEstado(Long prescripcionId, ActualizarEstadoRequest body) {
        try {
            rest.patch()
                    .uri("/api/atencion/prescripciones/{id}/estado", prescripcionId)
                    .headers(this::cabeceras)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .exchange((req, res) -> {
                        int s = res.getStatusCode().value();
                        if (res.getStatusCode().is2xxSuccessful()) return Boolean.TRUE;
                        if (s == 400 || s == 404 || s == 409) {
                            throw new RespuestaRemotaException(s, "ms-atencion rechazó la notificación con HTTP " + s);
                        }
                        throw new ServicioNoDisponibleException("ms-atencion respondió HTTP " + s + " al notificar estado");
                    });
        } catch (RestClientException e) {
            throw new ServicioNoDisponibleException("No se pudo contactar a ms-atencion: " + e.getMessage(), e);
        }
    }

    private void cabeceras(HttpHeaders h) {
        String cid = MDC.get("correlationId");
        if (cid != null) h.set(CORRELATION_HEADER, cid);
    }
}
