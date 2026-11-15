package ar.edu.utn.bda.farmacia.services;

import ar.edu.utn.bda.farmacia.models.AlertaMedicamento;
import ar.edu.utn.bda.farmacia.models.EstadoRevisionFda;
import ar.edu.utn.bda.farmacia.models.Medicamento;
import ar.edu.utn.bda.farmacia.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.bda.farmacia.exceptions.ServicioNoDisponibleException;
import ar.edu.utn.bda.farmacia.repositories.AlertaMedicamentoRepository;
import ar.edu.utn.bda.farmacia.repositories.MedicamentoRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AptitudServiceTest {
    MedicamentoRepository medicamentos = mock(MedicamentoRepository.class);
    AlertaMedicamentoRepository alertas = mock(AlertaMedicamentoRepository.class);
    AptitudService service = new AptitudService(medicamentos, alertas);

    private Medicamento med(EstadoRevisionFda estado) {
        Medicamento m = new Medicamento();
        m.setId(1L);
        m.setCodigoCatalogo("AMOX-500");
        m.setEstadoRevisionFda(estado);
        when(medicamentos.findByCodigoCatalogo("AMOX-500")).thenReturn(Optional.of(m));
        return m;
    }

    @Test
    void codigo_inexistente_404() {
        when(medicamentos.findByCodigoCatalogo("X")).thenReturn(Optional.empty());
        assertThrows(RecursoNoEncontradoException.class, () -> service.evaluar("X"));
    }

    @Test
    void sin_verificacion_inicial_503() {
        med(EstadoRevisionFda.PENDIENTE_INICIAL);
        assertThrows(ServicioNoDisponibleException.class, () -> service.evaluar("AMOX-500"));
    }

    @Test
    void con_alerta_activa_no_es_apto() {
        Medicamento m = med(EstadoRevisionFda.CON_ALERTA_ACTIVA);
        AlertaMedicamento a = new AlertaMedicamento();
        a.setRecallNumber("D-0123-2026");
        when(alertas.findByMedicamentoIdAndActivaTrue(m.getId())).thenReturn(List.of(a));
        var r = service.evaluar("AMOX-500");
        assertFalse(r.apto());
        assertTrue(r.alertaActiva());
        assertTrue(r.motivo().contains("D-0123-2026"));
    }

    @Test
    void revision_externa_pendiente_conserva_aptitud() {
        med(EstadoRevisionFda.REVISION_EXTERNA_PENDIENTE);
        when(alertas.findByMedicamentoIdAndActivaTrue(1L)).thenReturn(List.of());
        assertTrue(service.evaluar("AMOX-500").apto());
    }
}
