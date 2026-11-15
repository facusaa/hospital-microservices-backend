package ar.edu.utn.bda.farmacia.services;

import ar.edu.utn.bda.farmacia.services.AtencionClient;
import ar.edu.utn.bda.farmacia.dto.PrescripcionRemota;
import ar.edu.utn.bda.farmacia.models.*;
import ar.edu.utn.bda.farmacia.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.bda.farmacia.exceptions.ReglaNegocioException;
import ar.edu.utn.bda.farmacia.exceptions.ServicioNoDisponibleException;
import ar.edu.utn.bda.farmacia.repositories.*;
import ar.edu.utn.bda.farmacia.services.Texto;
import ar.edu.utn.bda.farmacia.dto.DispensacionRequest;
import ar.edu.utn.bda.farmacia.dto.DispensacionResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * DispensaciÃ³n controlada (secciones 4.2 y 5.2):
 *  1) idempotencia por solicitudId y por prescripcionId;
 *  2) verificaciÃ³n de la receta en ms-atencion (sin fallback permisivo: si no responde -> 503);
 *  3) control sanitario local (alertas / revisiÃ³n FDA);
 *  4) selecciÃ³n FEFO + descuento atÃ³mico con bloqueo pesimista, en UNA transacciÃ³n local;
 *  5) notificaciÃ³n a ms-atencion FUERA de la transacciÃ³n (con reintentos y reconciliaciÃ³n).
 */
@Service
public class DispensacionService {
    private static final List<EstadoDispensacion> EXITOSOS =
            List.of(EstadoDispensacion.ENTREGADO, EstadoDispensacion.ENTREGADO_PENDIENTE_NOTIFICACION);

    private final DispensacionRepository dispensaciones;
    private final NotificacionPendienteRepository notificaciones;
    private final MedicamentoRepository medicamentos;
    private final LoteStockRepository lotes;
    private final AlertaMedicamentoRepository alertas;
    private final AtencionClient atencion;
    private final NotificacionService notificacionService;
    private final AuditoriaService auditoria;
    private final TransactionTemplate tx;

    public DispensacionService(DispensacionRepository dispensaciones, NotificacionPendienteRepository notificaciones,
                               MedicamentoRepository medicamentos, LoteStockRepository lotes,
                               AlertaMedicamentoRepository alertas, AtencionClient atencion,
                               NotificacionService notificacionService, AuditoriaService auditoria,
                               TransactionTemplate tx) {
        this.dispensaciones = dispensaciones;
        this.notificaciones = notificaciones;
        this.medicamentos = medicamentos;
        this.lotes = lotes;
        this.alertas = alertas;
        this.atencion = atencion;
        this.notificacionService = notificacionService;
        this.auditoria = auditoria;
        this.tx = tx;
    }

    private record Creada(Long dispensacionId, Long notificacionId) {}

    public ResultadoDispensacion dispensar(DispensacionRequest req, String usuario) {
        // 1. Idempotencia por solicitudId
        Optional<Dispensacion> previa = dispensaciones.findBySolicitudId(req.solicitudId());
        if (previa.isPresent()) return repetida(previa.get(), req);

        // 2. Una Ãºnica dispensaciÃ³n exitosa por prescripciÃ³n
        dispensaciones.findFirstByPrescripcionIdAndEstadoIn(req.prescripcionId(), EXITOSOS).ifPresent(d -> {
            throw new ReglaNegocioException("La prescripciÃ³n " + req.prescripcionId()
                    + " ya posee una dispensaciÃ³n exitosa (dispensacionId=" + d.getId() + ")");
        });

        // 3. VerificaciÃ³n en ms-atencion: sin respuesta confiable NO se entrega (503)
        PrescripcionRemota p = atencion.obtenerPrescripcion(req.prescripcionId());
        if (!"EMITIDA".equals(p.estado())) {
            throw new ReglaNegocioException("La prescripciÃ³n " + req.prescripcionId() + " estÃ¡ en estado "
                    + p.estado() + "; sÃ³lo las EMITIDA pueden dispensarse");
        }
        if (p.cantidadIndicada() == null || p.cantidadIndicada() <= 0) {
            throw new ReglaNegocioException("La prescripciÃ³n no informa una cantidad indicada vÃ¡lida");
        }

        // 4. Control sanitario local (aplica tanto a VERIFICADA como a PENDIENTE)
        Medicamento med = medicamentos.findByCodigoCatalogo(p.medicamentoCodigo())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "El medicamento " + p.medicamentoCodigo() + " de la receta no existe en el catÃ¡logo"));
        if (med.getEstadoRevisionFda() == EstadoRevisionFda.PENDIENTE_INICIAL) {
            throw new ServicioNoDisponibleException("El medicamento " + med.getCodigoCatalogo()
                    + " no cuenta con una verificaciÃ³n sanitaria inicial; no puede dispensarse");
        }
        Optional<AlertaMedicamento> alerta = alertas.findFirstByMedicamentoIdAndActivaTrue(med.getId());
        if (alerta.isPresent() || med.getEstadoRevisionFda() == EstadoRevisionFda.CON_ALERTA_ACTIVA) {
            return rechazarPorAlerta(req, usuario, med, alerta);
        }
        return dispensarConStock(req, usuario, med, p.cantidadIndicada());
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public DispensacionResponse obtener(Long id) {
        return dispensaciones.findById(id).map(DispensacionResponse::from)
                .orElseThrow(() -> new RecursoNoEncontradoException("DispensaciÃ³n " + id + " inexistente"));
    }

    // ---------------------------------------------------------------- caso A: alerta sanitaria
    private ResultadoDispensacion rechazarPorAlerta(DispensacionRequest req, String usuario, Medicamento med,
                                                    Optional<AlertaMedicamento> alerta) {
        String recall = alerta.map(AlertaMedicamento::getRecallNumber).orElse("N/D");
        String motivo = "Alerta sanitaria activa (Recall ID: " + recall + ") sobre " + med.getCodigoCatalogo();
        Creada c;
        try {
            c = tx.execute(st -> {
                Dispensacion d = nueva(req, usuario, med);
                d.setCantidadTotal(0);
                d.setEstado(EstadoDispensacion.RECHAZADO);
                d.setMotivoRechazo(Texto.truncar(motivo, 150));
                d = dispensaciones.saveAndFlush(d);
                NotificacionPendiente n = notificaciones.save(notificacion(d, EstadoObjetivo.ANULADA));
                auditoria.registrar(TipoOperacion.DISPENSACION, med.getId(), "RECHAZADO", motivo);
                return new Creada(d.getId(), n.getId());
            });
        } catch (DataIntegrityViolationException e) {
            return concurrente(req);
        }
        notificacionService.notificarConReintentos(c.notificacionId());
        throw new ReglaNegocioException(motivo + ". DispensaciÃ³n rechazada y anulaciÃ³n de la prescripciÃ³n notificada"
                + " (dispensacionId=" + c.dispensacionId() + ")");
    }

    // ---------------------------------------------------------------- caso B: FEFO atÃ³mico
    private ResultadoDispensacion dispensarConStock(DispensacionRequest req, String usuario, Medicamento med,
                                                    int cantidad) {
        Creada c;
        try {
            c = tx.execute(st -> {
                List<LoteStock> elegibles = lotes.findElegiblesParaDispensar(med.getId()); // FOR UPDATE, orden FEFO
                int disponible = elegibles.stream().mapToInt(LoteStock::getCantidadDisponible).sum();
                if (disponible < cantidad) {
                    throw new ReglaNegocioException("Stock insuficiente en lotes aptos de " + med.getCodigoCatalogo()
                            + ": requerido " + cantidad + ", disponible " + disponible
                            + ". No se realizan entregas parciales.");
                }
                Dispensacion d = nueva(req, usuario, med);
                d.setCantidadTotal(cantidad);
                d.setEstado(EstadoDispensacion.ENTREGADO_PENDIENTE_NOTIFICACION);

                int pendiente = cantidad;
                for (LoteStock l : elegibles) {
                    if (pendiente == 0) break;
                    int tomar = Math.min(pendiente, l.getCantidadDisponible());
                    l.setCantidadDisponible(l.getCantidadDisponible() - tomar);
                    if (l.getCantidadDisponible() == 0) l.setEstado(EstadoLote.AGOTADO);
                    DetalleDispensacion det = new DetalleDispensacion();
                    det.setDispensacion(d);
                    det.setLoteStock(l);
                    det.setCantidadDescontada(tomar);
                    d.getDetalles().add(det);
                    pendiente -= tomar;
                }
                d = dispensaciones.saveAndFlush(d); // el Ã­ndice Ãºnico parcial actÃºa como red de seguridad
                NotificacionPendiente n = notificaciones.save(notificacion(d, EstadoObjetivo.DISPENSADA));
                return new Creada(d.getId(), n.getId());
            });
        } catch (ReglaNegocioException e) {
            auditoria.registrar(TipoOperacion.DISPENSACION, med.getId(), "RECHAZADA_STOCK", e.getMessage());
            throw e;
        } catch (DataIntegrityViolationException e) {
            return concurrente(req);
        }
        auditoria.registrar(TipoOperacion.DISPENSACION, med.getId(), "ENTREGADO_PENDIENTE",
                "DispensaciÃ³n " + c.dispensacionId() + " de " + cantidad + " u. de " + med.getCodigoCatalogo()
                        + " (prescripciÃ³n " + req.prescripcionId() + ")");

        // Fuera de la transacciÃ³n: ya no hay locks de fila retenidos mientras se hace HTTP.
        notificacionService.notificarConReintentos(c.notificacionId());
        return new ResultadoDispensacion(comprobante(c.dispensacionId()), false);
    }

    // ---------------------------------------------------------------- helpers
    private ResultadoDispensacion repetida(Dispensacion d, DispensacionRequest req) {
        if (!d.getPrescripcionId().equals(req.prescripcionId())) {
            throw new ReglaNegocioException("El solicitudId " + req.solicitudId()
                    + " ya fue utilizado para otra prescripciÃ³n");
        }
        notificacionService.reintentarPorDispensacion(d.getId()); // aprovecha para reintentar notificaciÃ³n pendiente
        DispensacionResponse r = comprobante(d.getId());
        if (r.estado() == EstadoDispensacion.RECHAZADO) {
            throw new ReglaNegocioException("La solicitud ya habÃ­a sido rechazada: " + r.motivoRechazo());
        }
        return new ResultadoDispensacion(r, true);
    }

    /** ColisiÃ³n por concurrencia (mismo solicitudId o misma prescripciÃ³n entregada en paralelo). */
    private ResultadoDispensacion concurrente(DispensacionRequest req) {
        Optional<Dispensacion> d = dispensaciones.findBySolicitudId(req.solicitudId());
        if (d.isPresent()) return repetida(d.get(), req);
        throw new ReglaNegocioException("La prescripciÃ³n " + req.prescripcionId()
                + " ya fue dispensada por una solicitud concurrente");
    }

    private DispensacionResponse comprobante(Long id) {
        return tx.execute(st -> dispensaciones.findById(id).map(DispensacionResponse::from)
                .orElseThrow(() -> new RecursoNoEncontradoException("DispensaciÃ³n " + id + " inexistente")));
    }

    private Dispensacion nueva(DispensacionRequest req, String usuario, Medicamento med) {
        Dispensacion d = new Dispensacion();
        d.setSolicitudId(req.solicitudId());
        d.setPrescripcionId(req.prescripcionId());
        d.setMedicamento(med);
        d.setFechaHora(LocalDateTime.now());
        d.setUsuarioFarmacia(Texto.truncar(usuario, 50));
        return d;
    }

    private NotificacionPendiente notificacion(Dispensacion d, EstadoObjetivo objetivo) {
        NotificacionPendiente n = new NotificacionPendiente();
        n.setDispensacion(d);
        n.setPrescripcionId(d.getPrescripcionId());
        n.setSolicitudId(d.getSolicitudId());
        n.setEstadoObjetivo(objetivo);
        n.setEstadoEnvio(EstadoEnvio.PENDIENTE);
        n.setIntentos(0);
        n.setFechaCreacion(LocalDateTime.now());
        n.setFechaActualizacion(LocalDateTime.now());
        return n;
    }
}
