package ar.edu.utn.bda.farmacia.repositories;

import ar.edu.utn.bda.farmacia.models.LoteStock;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface LoteStockRepository extends JpaRepository<LoteStock, Long> {

    /**
     * Lotes elegibles (4 condiciones simultÃ¡neas) en orden FEFO, con bloqueo pesimista de escritura.
     * Debe invocarse dentro de una transacciÃ³n.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "5000"))
    @Query("""
           select l from LoteStock l
           where l.medicamento.id = :medicamentoId
             and l.estado = ar.edu.utn.bda.farmacia.models.EstadoLote.APTO
             and l.fechaVencimiento > CURRENT_DATE
             and l.cantidadDisponible > 0
             and l.motivoBloqueo is null
           order by l.fechaVencimiento asc, l.id asc
           """)
    List<LoteStock> findElegiblesParaDispensar(@Param("medicamentoId") Long medicamentoId);

    List<LoteStock> findByMedicamentoIdOrderByFechaVencimientoAscIdAsc(Long medicamentoId);

    boolean existsByNumeroLote(String numeroLote);

    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("""
           update LoteStock l set l.estado = ar.edu.utn.bda.farmacia.models.EstadoLote.VENCIDO
           where l.estado = ar.edu.utn.bda.farmacia.models.EstadoLote.APTO
             and l.fechaVencimiento <= CURRENT_DATE
           """)
    int marcarVencidos();
}
