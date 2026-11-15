package ar.edu.utn.bda.farmacia.services;

import ar.edu.utn.bda.farmacia.models.*;
import ar.edu.utn.bda.farmacia.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.bda.farmacia.exceptions.ReglaNegocioException;
import ar.edu.utn.bda.farmacia.repositories.AlertaMedicamentoRepository;
import ar.edu.utn.bda.farmacia.repositories.LoteStockRepository;
import ar.edu.utn.bda.farmacia.repositories.MedicamentoRepository;
import ar.edu.utn.bda.farmacia.services.Texto;
import ar.edu.utn.bda.farmacia.dto.InventarioResponse;
import ar.edu.utn.bda.farmacia.dto.LoteRequest;
import ar.edu.utn.bda.farmacia.dto.LoteResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class LoteService {
    private final MedicamentoRepository medicamentos;
    private final LoteStockRepository lotes;
    private final AlertaMedicamentoRepository alertas;
    private final AuditoriaService auditoria;

    public LoteService(MedicamentoRepository medicamentos, LoteStockRepository lotes,
                       AlertaMedicamentoRepository alertas, AuditoriaService auditoria) {
        this.medicamentos = medicamentos;
        this.lotes = lotes;
        this.alertas = alertas;
        this.auditoria = auditoria;
    }

    /** Ingreso de lote: si el medicamento tiene alerta activa, el lote ingresa BLOQUEADO. */
    @Transactional
    public LoteResponse registrar(LoteRequest req) {
        Medicamento m = medicamentos.findByCodigoCatalogo(req.medicamentoCodigo())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "El medicamento " + req.medicamentoCodigo() + " no existe en el catÃ¡logo"));
        if (lotes.existsByNumeroLote(req.numeroLote())) {
            throw new ReglaNegocioException("Ya existe un lote con nÃºmero " + req.numeroLote());
        }
        LoteStock l = new LoteStock();
        l.setMedicamento(m);
        l.setNumeroLote(req.numeroLote().trim());
        l.setFechaVencimiento(req.fechaVencimiento());
        l.setCantidadInicial(req.cantidadInicial());
        l.setCantidadDisponible(req.cantidadInicial());
        l.setEstado(EstadoLote.APTO);

        boolean conAlerta = m.getEstadoRevisionFda() == EstadoRevisionFda.CON_ALERTA_ACTIVA;
        if (conAlerta) {
            String recall = alertas.findFirstByMedicamentoIdAndActivaTrue(m.getId())
                    .map(AlertaMedicamento::getRecallNumber).orElse("N/D");
            l.setEstado(EstadoLote.BLOQUEADO);
            l.setMotivoBloqueo(Texto.truncar(ReglasAlerta.PREFIJO_PREVENTIVO + recall, 150));
        }
        l = lotes.save(l);
        if (conAlerta) {
            auditoria.registrar(TipoOperacion.BLOQUEO_LOTE, m.getId(), "BLOQUEADO",
                    "Lote " + l.getNumeroLote() + " ingresÃ³ bloqueado: " + l.getMotivoBloqueo());
        }
        return LoteResponse.from(l);
    }

    /** Inventario por medicamento. Aprovecha para pasar a VENCIDO los lotes APTO ya caducados. */
    @Transactional
    public List<InventarioResponse> inventario() {
        lotes.marcarVencidos();
        LocalDate hoy = LocalDate.now();
        return medicamentos.findAll().stream().map(m -> {
            List<LoteStock> ls = lotes.findByMedicamentoIdOrderByFechaVencimientoAscIdAsc(m.getId());
            int dispensable = ls.stream()
                    .filter(l -> l.getEstado() == EstadoLote.APTO && l.getFechaVencimiento().isAfter(hoy)
                            && l.getMotivoBloqueo() == null)
                    .mapToInt(LoteStock::getCantidadDisponible).sum();
            return new InventarioResponse(m.getCodigoCatalogo(), m.getNombreComercial(), m.getEstadoRevisionFda(),
                    dispensable, ls.stream().map(LoteResponse::from).toList());
        }).toList();
    }

    @Transactional
    public int marcarVencidos() {
        return lotes.marcarVencidos();
    }
}
