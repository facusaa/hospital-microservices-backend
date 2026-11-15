package ar.edu.utn.bda.farmacia.services;

import ar.edu.utn.bda.farmacia.services.AtencionClient;
import ar.edu.utn.bda.farmacia.dto.PrescripcionRemota;
import ar.edu.utn.bda.farmacia.models.*;
import ar.edu.utn.bda.farmacia.exceptions.ReglaNegocioException;
import ar.edu.utn.bda.farmacia.exceptions.ServicioNoDisponibleException;
import ar.edu.utn.bda.farmacia.repositories.*;
import ar.edu.utn.bda.farmacia.dto.DispensacionRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DispensacionServiceTest {
    DispensacionRepository dispensaciones = mock(DispensacionRepository.class);
    NotificacionPendienteRepository notificaciones = mock(NotificacionPendienteRepository.class);
    MedicamentoRepository medicamentos = mock(MedicamentoRepository.class);
    LoteStockRepository lotes = mock(LoteStockRepository.class);
    AlertaMedicamentoRepository alertas = mock(AlertaMedicamentoRepository.class);
    AtencionClient atencion = mock(AtencionClient.class);
    NotificacionService notificacionService = mock(NotificacionService.class);
    AuditoriaService auditoria = mock(AuditoriaService.class);

    DispensacionService service;
    Medicamento med;
    DispensacionRequest req = new DispensacionRequest(UUID.randomUUID(), 402L, "F-88412");

    @BeforeEach
    void setUp() {
        service = new DispensacionService(dispensaciones, notificaciones, medicamentos, lotes, alertas, atencion,
                notificacionService, auditoria, new TransactionTemplate(mock(PlatformTransactionManager.class)));
        med = new Medicamento();
        med.setId(1L);
        med.setCodigoCatalogo("AMOX-500");
        med.setNombreComercial("Amoxicilina 500mg");
        med.setEstadoRevisionFda(EstadoRevisionFda.SIN_ALERTAS);
        when(dispensaciones.findBySolicitudId(any())).thenReturn(Optional.empty());
        when(dispensaciones.findFirstByPrescripcionIdAndEstadoIn(any(), any())).thenReturn(Optional.empty());
        when(medicamentos.findByCodigoCatalogo("AMOX-500")).thenReturn(Optional.of(med));
        when(alertas.findFirstByMedicamentoIdAndActivaTrue(1L)).thenReturn(Optional.empty());
    }

    private PrescripcionRemota receta(String estado, int cantidad) {
        return new PrescripcionRemota(402L, 85L, 10L, 5L, "AMOX-500", cantidad, 8, estado, "VERIFICADA");
    }

    private LoteStock lote(long id, String numero, int dias, int cantidad) {
        LoteStock l = new LoteStock();
        l.setId(id);
        l.setMedicamento(med);
        l.setNumeroLote(numero);
        l.setFechaVencimiento(LocalDate.now().plusDays(dias));
        l.setCantidadInicial(cantidad);
        l.setCantidadDisponible(cantidad);
        l.setEstado(EstadoLote.APTO);
        return l;
    }

    @Test
    void ms_atencion_caido_devuelve_503_y_no_toca_stock() {
        when(atencion.obtenerPrescripcion(402L)).thenThrow(new ServicioNoDisponibleException("timeout"));
        assertThrows(ServicioNoDisponibleException.class, () -> service.dispensar(req, "F-1"));
        verifyNoInteractions(lotes);
    }

    @Test
    void prescripcion_no_emitida_se_rechaza_con_conflicto() {
        when(atencion.obtenerPrescripcion(402L)).thenReturn(receta("DISPENSADA", 16));
        assertThrows(ReglaNegocioException.class, () -> service.dispensar(req, "F-1"));
        verifyNoInteractions(lotes);
    }

    @Test
    void stock_insuficiente_no_descuenta_nada() {
        LoteStock a = lote(1, "A", 10, 5);
        when(atencion.obtenerPrescripcion(402L)).thenReturn(receta("EMITIDA", 16));
        when(lotes.findElegiblesParaDispensar(1L)).thenReturn(List.of(a));
        assertThrows(ReglaNegocioException.class, () -> service.dispensar(req, "F-1"));
        assertEquals(5, a.getCantidadDisponible());
        verify(dispensaciones, never()).saveAndFlush(any());
    }

    @Test
    void fefo_consume_primero_el_lote_que_vence_antes_y_completa_con_el_siguiente() {
        LoteStock a = lote(1, "LOT-A", 10, 10);
        LoteStock b = lote(2, "LOT-B", 20, 10);
        when(atencion.obtenerPrescripcion(402L)).thenReturn(receta("EMITIDA", 16));
        when(lotes.findElegiblesParaDispensar(1L)).thenReturn(List.of(a, b)); // ya viene en orden FEFO

        AtomicReference<Dispensacion> guardada = new AtomicReference<>();
        when(dispensaciones.saveAndFlush(any(Dispensacion.class))).thenAnswer(inv -> {
            Dispensacion d = inv.getArgument(0);
            d.setId(1058L);
            guardada.set(d);
            return d;
        });
        when(dispensaciones.findById(1058L)).thenAnswer(inv -> Optional.of(guardada.get()));
        when(notificaciones.save(any(NotificacionPendiente.class))).thenAnswer(inv -> {
            NotificacionPendiente n = inv.getArgument(0);
            n.setId(7L);
            return n;
        });

        var resultado = service.dispensar(req, "F-88412");

        assertFalse(resultado.repetida());
        assertEquals(0, a.getCantidadDisponible());
        assertEquals(EstadoLote.AGOTADO, a.getEstado());
        assertEquals(4, b.getCantidadDisponible());
        assertEquals(EstadoLote.APTO, b.getEstado());
        var detalles = resultado.comprobante().detalles();
        assertEquals(2, detalles.size());
        assertEquals("LOT-A", detalles.get(0).loteNumero());
        assertEquals(10, detalles.get(0).cantidadDescontada());
        assertEquals(6, detalles.get(1).cantidadDescontada());
        assertEquals(EstadoDispensacion.ENTREGADO_PENDIENTE_NOTIFICACION, guardada.get().getEstado());
        verify(notificacionService).notificarConReintentos(7L);
    }
}
