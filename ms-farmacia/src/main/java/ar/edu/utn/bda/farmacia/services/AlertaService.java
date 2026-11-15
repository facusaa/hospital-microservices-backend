package ar.edu.utn.bda.farmacia.services;

import ar.edu.utn.bda.farmacia.services.OpenFdaClient;
import ar.edu.utn.bda.farmacia.dto.RecallFda;
import ar.edu.utn.bda.farmacia.dto.ResultadoFda;
import ar.edu.utn.bda.farmacia.models.*;
import ar.edu.utn.bda.farmacia.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.bda.farmacia.repositories.AlertaMedicamentoRepository;
import ar.edu.utn.bda.farmacia.repositories.LoteStockRepository;
import ar.edu.utn.bda.farmacia.repositories.MedicamentoRepository;
import ar.edu.utn.bda.farmacia.services.Texto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * SincronizaciÃ³n con OpenFDA (secciÃ³n 4.3). La llamada HTTP se realiza FUERA de toda transacciÃ³n;
 * sÃ³lo la aplicaciÃ³n del resultado (alertas + bloqueos de lotes) es transaccional.
 */
@Service
public class AlertaService {
    private static final Logger log = LoggerFactory.getLogger(AlertaService.class);

    private final MedicamentoRepository medicamentos;
    private final AlertaMedicamentoRepository alertas;
    private final LoteStockRepository lotes;
    private final OpenFdaClient fda;
    private final AuditoriaService auditoria;
    private final TransactionTemplate tx;

    public AlertaService(MedicamentoRepository medicamentos, AlertaMedicamentoRepository alertas,
                         LoteStockRepository lotes, OpenFdaClient fda, AuditoriaService auditoria,
                         TransactionTemplate tx) {
        this.medicamentos = medicamentos;
        this.alertas = alertas;
        this.lotes = lotes;
        this.fda = fda;
        this.auditoria = auditoria;
        this.tx = tx;
    }

    public ResultadoSincronizacion sincronizar(Long medicamentoId) {
        Medicamento m = medicamentos.findById(medicamentoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Medicamento " + medicamentoId + " inexistente"));
        return sincronizar(m);
    }

    public ResultadoSincronizacion sincronizar(Medicamento medicamento) {
        final Long id = medicamento.getId();
        final ResultadoFda res = fda.consultar(medicamento.getTerminoBusquedaFda());
        return tx.execute(st -> res.exito() ? aplicarExito(id, res) : aplicarFallo(id, res.error()));
    }

    /** Refresco periódico del catálogo clasificado (lo invoca el scheduler). */
    public void sincronizarTodos() {
        for (Medicamento m : medicamentos.findAll()) {
            if (m.getEstadoRevisionFda() == EstadoRevisionFda.PENDIENTE_INICIAL) {
                continue;
            }
            try {
                sincronizar(m);
            } catch (RuntimeException e) {
                log.warn("Falló la sincronización de {}: {}", m.getCodigoCatalogo(), e.getMessage());
            }
        }
    }

    private ResultadoSincronizacion aplicarExito(Long id, ResultadoFda res) {
        Medicamento med = medicamentos.findById(id).orElseThrow();
        List<AlertaMedicamento> existentes = new ArrayList<>(alertas.findByMedicamentoId(id));
        List<LoteStock> todos = lotes.findByMedicamentoIdOrderByFechaVencimientoAscIdAsc(id);
        LocalDateTime ahora = LocalDateTime.now();
        Set<String> activos = new LinkedHashSet<>();
        int bloqueados = 0;

        for (RecallFda rc : res.recalls()) {
            if (rc.recallNumber() == null || rc.recallNumber().isBlank()) continue;
            boolean impeditiva = ReglasAlerta.esImpeditiva(rc);

            AlertaMedicamento a = existentes.stream()
                    .filter(x -> x.getRecallNumber().equals(rc.recallNumber()))
                    .findFirst()
                    .orElseGet(() -> {
                        AlertaMedicamento n = new AlertaMedicamento();
                        n.setMedicamento(med);
                        n.setRecallNumber(Texto.truncar(rc.recallNumber(), 60));
                        n.setFechaDeteccion(ahora);
                        existentes.add(n);
                        return n;
                    });
            List<LoteStock> mencionados = ReglasAlerta.lotesMencionados(todos, rc.codeInfo());
            a.setClasificacion(Texto.truncar(rc.classification() == null ? "N/D" : rc.classification(), 20));
            a.setEstadoFda(Texto.truncar(rc.status() == null ? "N/D" : rc.status(), 30));
            a.setMotivoRetiro(rc.reasonForRecall() == null ? "Sin motivo informado" : rc.reasonForRecall());
            a.setCodeInfoLotes(rc.codeInfo());
            a.setActiva(impeditiva);
            a.setAlcance(impeditiva && !mencionados.isEmpty() ? AlcanceAlerta.LOTE_ESPECIFICO
                    : AlcanceAlerta.PREVENTIVO_MEDICAMENTO);
            alertas.save(a);

            if (impeditiva) {
                activos.add(rc.recallNumber());
                for (LoteStock l : mencionados) {
                    if (l.getEstado() == EstadoLote.APTO) {
                        bloquear(l, ReglasAlerta.PREFIJO_LOTE + rc.recallNumber());
                        bloqueados++;
                    }
                }
            }
        }

        // Alertas antes activas que ya no figuran como impeditivas en OpenFDA
        for (AlertaMedicamento a : existentes) {
            if (a.isActiva() && !activos.contains(a.getRecallNumber())) {
                a.setActiva(false);
                alertas.save(a);
            }
        }

        // Liberar lotes bloqueados por un recall FDA que ya no estÃ¡ activo
        for (LoteStock l : todos) {
            if (l.getEstado() == EstadoLote.BLOQUEADO && ReglasAlerta.esBloqueoFda(l.getMotivoBloqueo())
                    && !activos.contains(ReglasAlerta.recallDe(l.getMotivoBloqueo()))) {
                liberar(l);
            }
        }

        if (!activos.isEmpty()) {
            // PolÃ­tica preventiva: toda alerta Class I/II activa bloquea los lotes APTO del medicamento.
            String recall = activos.iterator().next();
            med.setEstadoRevisionFda(EstadoRevisionFda.CON_ALERTA_ACTIVA);
            for (LoteStock l : todos) {
                if (l.getEstado() == EstadoLote.APTO) {
                    bloquear(l, ReglasAlerta.PREFIJO_PREVENTIVO + recall);
                    bloqueados++;
                }
            }
        } else {
            med.setEstadoRevisionFda(EstadoRevisionFda.SIN_ALERTAS);
        }
        med.setFechaUltimaConsultaFda(ahora);
        medicamentos.save(med);

        String detalle = res.recalls().size() + " recall(s) devueltos por OpenFDA; " + activos.size()
                + " impeditivo(s); " + bloqueados + " lote(s) bloqueado(s)";
        auditoria.registrar(TipoOperacion.CONSULTA_OPENFDA, id,
                activos.isEmpty() ? "SIN_ALERTAS" : "CON_ALERTA_ACTIVA", detalle);
        return new ResultadoSincronizacion(med.getCodigoCatalogo(), med.getEstadoRevisionFda(), true,
                activos.size(), bloqueados, detalle);
    }

    private ResultadoSincronizacion aplicarFallo(Long id, String error) {
        Medicamento med = medicamentos.findById(id).orElseThrow();
        // Una falla externa NUNCA equivale a "sin alertas" ni desbloquea lotes.
        if (med.getEstadoRevisionFda() == EstadoRevisionFda.SIN_ALERTAS) {
            med.setEstadoRevisionFda(EstadoRevisionFda.REVISION_EXTERNA_PENDIENTE);
            medicamentos.save(med);
        }
        auditoria.registrar(TipoOperacion.CONSULTA_OPENFDA, id, "ERROR", error);
        return new ResultadoSincronizacion(med.getCodigoCatalogo(), med.getEstadoRevisionFda(), false,
                alertas.countByMedicamentoIdAndActivaTrue(id), 0, error);
    }

    private void bloquear(LoteStock l, String motivo) {
        l.setEstado(EstadoLote.BLOQUEADO);
        l.setMotivoBloqueo(Texto.truncar(motivo, 150));
        lotes.save(l);
        auditoria.registrar(TipoOperacion.BLOQUEO_LOTE, l.getMedicamento().getId(), "BLOQUEADO",
                "Lote " + l.getNumeroLote() + ": " + motivo);
    }

    private void liberar(LoteStock l) {
        String previo = l.getMotivoBloqueo();
        l.setMotivoBloqueo(null);
        if (!l.getFechaVencimiento().isAfter(LocalDate.now())) l.setEstado(EstadoLote.VENCIDO);
        else if (l.getCantidadDisponible() == 0) l.setEstado(EstadoLote.AGOTADO);
        else l.setEstado(EstadoLote.APTO);
        lotes.save(l);
        auditoria.registrar(TipoOperacion.BLOQUEO_LOTE, l.getMedicamento().getId(), "LIBERADO",
                "Lote " + l.getNumeroLote() + " liberado (" + previo + " ya no estÃ¡ activo)");
    }
}
