package ar.edu.utn.bda.farmacia.services;

import ar.edu.utn.bda.farmacia.config.CorrelationIdFilter;
import ar.edu.utn.bda.farmacia.models.AuditoriaFarmacia;
import ar.edu.utn.bda.farmacia.models.TipoOperacion;
import ar.edu.utn.bda.farmacia.repositories.AuditoriaFarmaciaRepository;
import ar.edu.utn.bda.farmacia.services.Texto;
import ar.edu.utn.bda.farmacia.dto.AuditoriaResponse;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** Si se invoca dentro de una transacciÃ³n se une a ella; fuera de ella persiste por su cuenta. */
@Service
public class AuditoriaService {
    private final AuditoriaFarmaciaRepository repo;

    public AuditoriaService(AuditoriaFarmaciaRepository repo) {
        this.repo = repo;
    }

    public void registrar(TipoOperacion tipo, Long medicamentoId, String resultado, String detalle) {
        AuditoriaFarmacia a = new AuditoriaFarmacia();
        a.setFechaHora(LocalDateTime.now());
        a.setTipoOperacion(tipo);
        a.setMedicamentoId(medicamentoId);
        a.setResultado(Texto.truncar(resultado, 40));
        a.setDetalle(detalle == null || detalle.isBlank() ? "-" : detalle);
        a.setCorrelationId(Texto.truncar(MDC.get(CorrelationIdFilter.MDC_KEY), 64));
        repo.save(a);
    }

    @Transactional(readOnly = true)
    public Page<AuditoriaResponse> listar(int page, int size) {
        return repo.findAll(PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200),
                Sort.by(Sort.Direction.DESC, "fechaHora", "id"))).map(AuditoriaResponse::from);
    }
}
