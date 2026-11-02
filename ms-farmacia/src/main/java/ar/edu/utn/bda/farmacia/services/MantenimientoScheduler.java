package ar.edu.utn.bda.farmacia.services;

import ar.edu.utn.bda.farmacia.config.CorrelationIdFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Tareas programadas livianas: vencimiento de lotes y refresco periÃ³dico de alertas OpenFDA. */
@Component
public class MantenimientoScheduler {
    private static final Logger log = LoggerFactory.getLogger(MantenimientoScheduler.class);

    private final LoteService loteService;
    private final AlertaService alertaService;

    public MantenimientoScheduler(LoteService loteService, AlertaService alertaService) {
        this.loteService = loteService;
        this.alertaService = alertaService;
    }

    @Scheduled(fixedDelayString = "${app.mantenimiento.lotes-delay-ms:3600000}", initialDelayString = "10000")
    public void marcarLotesVencidos() {
        MDC.put(CorrelationIdFilter.MDC_KEY, "mantenimiento-" + UUID.randomUUID());
        try {
            int n = loteService.marcarVencidos();
            if (n > 0) log.info("{} lote(s) marcados como VENCIDO", n);
        } finally {
            MDC.remove(CorrelationIdFilter.MDC_KEY);
        }
    }

    @Scheduled(fixedDelayString = "${app.openfda.refresh-delay-ms:21600000}",
               initialDelayString = "${app.openfda.initial-delay-ms:120000}")
    public void refrescarAlertas() {
        MDC.put(CorrelationIdFilter.MDC_KEY, "openfda-refresh-" + UUID.randomUUID());
        try {
            alertaService.sincronizarTodos();
        } finally {
            MDC.remove(CorrelationIdFilter.MDC_KEY);
        }
    }
}
