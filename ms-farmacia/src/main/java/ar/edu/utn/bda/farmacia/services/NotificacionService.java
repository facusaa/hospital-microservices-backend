package ar.edu.utn.bda.farmacia.services;

import ar.edu.utn.bda.farmacia.dto.ActualizarEstadoRequest;
import ar.edu.utn.bda.farmacia.services.AtencionClient;
import ar.edu.utn.bda.farmacia.config.CorrelationIdFilter;
import ar.edu.utn.bda.farmacia.models.*;
import ar.edu.utn.bda.farmacia.exceptions.RespuestaRemotaException;
import ar.edu.utn.bda.farmacia.repositories.NotificacionPendienteRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * NotificaciÃ³n a ms-atencion (PATCH estado) con 3 reintentos inmediatos (backoff 200/400 ms) y
 * reconciliaciÃ³n periÃ³dica de las notificaciones que quedaron PENDIENTE (secciÃ³n 4.2.6).
 * Nunca se ejecuta dentro de la transacciÃ³n de descuento de stock.
 */
@Service
public class NotificacionService {
    private static final Logger log = LoggerFactory.getLogger(NotificacionService.class);
    private static final int MAX_INMEDIATOS = 3;
    private static final long BACKOFF_BASE_MS = 200;

    private final NotificacionPendienteRepository repo;
    private final AtencionClient atencion;
    private final AuditoriaService auditoria;
    private final TransactionTemplate tx;
    private final long graceMs;

    public NotificacionService(NotificacionPendienteRepository repo, AtencionClient atencion,
                               AuditoriaService auditoria, TransactionTemplate tx,
                               @Value("${app.reconciliacion.grace-ms:10000}") long graceMs) {
        this.repo = repo;
        this.atencion = atencion;
        this.auditoria = auditoria;
        this.tx = tx;
        this.graceMs = graceMs;
    }

    /** Hasta 3 intentos inmediatos con backoff exponencial corto. */
    public void notificarConReintentos(Long notificacionId) {
        for (int i = 0; i < MAX_INMEDIATOS; i++) {
            if (!intentarUnaVez(notificacionId)) return;
            if (i < MAX_INMEDIATOS - 1) dormir(BACKOFF_BASE_MS << i);
        }
    }

    public void reintentarPorDispensacion(Long dispensacionId) {
        repo.findByDispensacionId(dispensacionId)
                .filter(n -> n.getEstadoEnvio() == EstadoEnvio.PENDIENTE)
                .ifPresent(n -> notificarConReintentos(n.getId()));
    }

    /** Job de reconciliaciÃ³n: un intento por notificaciÃ³n pendiente, con token tÃ©cnico (client_credentials). */
    @Scheduled(fixedDelayString = "${app.reconciliacion.delay-ms:60000}",
               initialDelayString = "${app.reconciliacion.initial-delay-ms:30000}")
    public void reconciliar() {
        MDC.put(CorrelationIdFilter.MDC_KEY, "reconciliacion-" + UUID.randomUUID());
        try {
            List<NotificacionPendiente> pendientes = repo.findByEstadoEnvioAndFechaActualizacionBeforeOrderByIdAsc(
                    EstadoEnvio.PENDIENTE, LocalDateTime.now().minusNanos(graceMs * 1_000_000L));
            if (!pendientes.isEmpty()) log.info("Reconciliando {} notificaciÃ³n(es) pendiente(s)", pendientes.size());
            for (NotificacionPendiente n : pendientes) {
                try {
                    intentarUnaVez(n.getId());
                } catch (RuntimeException e) {
                    log.warn("ReconciliaciÃ³n de notificaciÃ³n {} fallÃ³: {}", n.getId(), e.getMessage());
                }
            }
        } finally {
            MDC.remove(CorrelationIdFilter.MDC_KEY);
        }
    }

    /** @return true si la notificaciÃ³n sigue PENDIENTE (conviene reintentar). */
    boolean intentarUnaVez(Long id) {
        NotificacionPendiente n = repo.findById(id).orElse(null);
        if (n == null || n.getEstadoEnvio() != EstadoEnvio.PENDIENTE) return false;
        String motivo = n.getEstadoObjetivo() == EstadoObjetivo.DISPENSADA
                ? "DispensaciÃ³n completada en farmacia hospitalaria"
                : "Anulada por alerta sanitaria detectada en dispensaciÃ³n";
        try {
            atencion.actualizarEstado(n.getPrescripcionId(), new ActualizarEstadoRequest(
                    n.getEstadoObjetivo().name(), n.getSolicitudId(), n.getDispensacion().getId(), motivo));
            cerrar(id, EstadoEnvio.COMPLETADA, null);
            return false;
        } catch (RespuestaRemotaException e) {
            cerrar(id, EstadoEnvio.DESCARTADA_CONFLICTO, e.getMessage());
            return false;
        } catch (RuntimeException e) {
            registrarFallo(id, e.getMessage());
            return true;
        }
    }

    private void cerrar(Long id, EstadoEnvio nuevo, String error) {
        tx.executeWithoutResult(st -> {
            NotificacionPendiente n = repo.findById(id).orElseThrow();
            n.setEstadoEnvio(nuevo);
            n.setIntentos(n.getIntentos() + 1);
            n.setUltimoError(error);
            if (nuevo == EstadoEnvio.COMPLETADA && n.getEstadoObjetivo() == EstadoObjetivo.DISPENSADA) {
                n.getDispensacion().setEstado(EstadoDispensacion.ENTREGADO);
            }
            repo.save(n);
            auditoria.registrar(TipoOperacion.NOTIFICACION_ATENCION, n.getDispensacion().getMedicamento().getId(),
                    nuevo.name(), "PrescripciÃ³n " + n.getPrescripcionId() + " -> " + n.getEstadoObjetivo()
                            + (error == null ? "" : " | " + error));
        });
    }

    private void registrarFallo(Long id, String error) {
        tx.executeWithoutResult(st -> {
            NotificacionPendiente n = repo.findById(id).orElseThrow();
            n.setIntentos(n.getIntentos() + 1);
            n.setUltimoError(error);
            repo.save(n);
        });
    }

    private void dormir(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
