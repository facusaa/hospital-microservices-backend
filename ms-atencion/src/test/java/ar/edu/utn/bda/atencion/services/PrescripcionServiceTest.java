package ar.edu.utn.bda.atencion.services;

import ar.edu.utn.bda.atencion.dto.PrescripcionRequest;
import ar.edu.utn.bda.atencion.dto.PrescripcionResponse;
import ar.edu.utn.bda.atencion.exceptions.AccesoProhibidoException;
import ar.edu.utn.bda.atencion.exceptions.ReglaNegocioVioladaException;
import ar.edu.utn.bda.atencion.models.Consulta;
import ar.edu.utn.bda.atencion.models.EstadoTurno;
import ar.edu.utn.bda.atencion.models.Paciente;
import ar.edu.utn.bda.atencion.models.Prescripcion;
import ar.edu.utn.bda.atencion.models.Profesional;
import ar.edu.utn.bda.atencion.models.Turno;
import ar.edu.utn.bda.atencion.repositories.ConsultaRepository;
import ar.edu.utn.bda.atencion.repositories.PrescripcionRepository;
import ar.edu.utn.bda.common.dto.ActualizarEstadoPrescripcionRequest;
import ar.edu.utn.bda.common.dto.EstadoPrescripcionActualizadoDTO;
import ar.edu.utn.bda.common.enums.EstadoPrescripcion;
import ar.edu.utn.bda.common.enums.EstadoValidacionFarmacia;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PrescripcionServiceTest {

    @Mock
    private PrescripcionRepository prescripcionRepository;

    @Mock
    private ConsultaRepository consultaRepository;

    @Mock
    private FarmaciaClient farmaciaClient;

    @Spy
    private Clock clock = Clock.fixed(Instant.parse("2026-10-28T10:00:00Z"), ZoneId.of("UTC"));

    @InjectMocks
    private PrescripcionService prescripcionService;

    private Consulta consulta;
    private Profesional profesional;

    @BeforeEach
    void setUp() {
        Paciente paciente = new Paciente();
        paciente.setId(1L);

        profesional = new Profesional();
        profesional.setId(1L);
        profesional.setMatricula("MP-1001");
        profesional.setHabilitado(true);

        Turno turno = Turno.programar(paciente, profesional, LocalDateTime.now(clock), 30);
        turno.setId(1L);
        turno.setEstado(EstadoTurno.ATENDIDO);

        consulta = new Consulta();
        consulta.setId(10L);
        consulta.setTurno(turno);
    }

    @Test
    @DisplayName("Emite receta como VERIFICADA cuando Farmacia responde apto")
    void emiteRecetaVerificada() {
        PrescripcionRequest req = new PrescripcionRequest(10L, "AMOX-500", 16, 8, "cada 12h");

        when(consultaRepository.findById(10L)).thenReturn(Optional.of(consulta));
        when(farmaciaClient.consultarAptitud("AMOX-500")).thenReturn(AptitudResultado.apto());
        when(prescripcionRepository.save(any(Prescripcion.class))).thenAnswer(inv -> {
            Prescripcion p = inv.getArgument(0);
            p.setId(402L);
            return p;
        });

        PrescripcionResponse resp = prescripcionService.emitirPrescripcion(req, "dr.gomez");

        assertThat(resp.prescripcionId()).isEqualTo(402L);
        assertThat(resp.estado()).isEqualTo(EstadoPrescripcion.EMITIDA);
        assertThat(resp.validacionFarmacia()).isEqualTo(EstadoValidacionFarmacia.VERIFICADA);
        assertThat(resp.advertencia()).isNull();
    }

    @Test
    @DisplayName("Aplica fallback a PENDIENTE cuando Farmacia esta caida")
    void emiteRecetaConFallbackPendiente() {
        PrescripcionRequest req = new PrescripcionRequest(10L, "AMOX-500", 16, 8, "cada 12h");

        when(consultaRepository.findById(10L)).thenReturn(Optional.of(consulta));
        when(farmaciaClient.consultarAptitud("AMOX-500")).thenReturn(AptitudResultado.noConcluyente("Timeout al conectar"));
        when(prescripcionRepository.save(any(Prescripcion.class))).thenAnswer(inv -> {
            Prescripcion p = inv.getArgument(0);
            p.setId(403L);
            return p;
        });

        PrescripcionResponse resp = prescripcionService.emitirPrescripcion(req, "dr.gomez");

        assertThat(resp.prescripcionId()).isEqualTo(403L);
        assertThat(resp.estado()).isEqualTo(EstadoPrescripcion.EMITIDA);
        assertThat(resp.validacionFarmacia()).isEqualTo(EstadoValidacionFarmacia.PENDIENTE);
        assertThat(resp.advertencia()).contains("ms-farmacia no pudo validar la aptitud");
    }

    @Test
    @DisplayName("Rechaza emitir receta con 403 si el usuario autenticado no es el profesional asignado")
    void rechazaProfesionalNoAsignado() {
        PrescripcionRequest req = new PrescripcionRequest(10L, "AMOX-500", 16, 8, "cada 12h");
        when(consultaRepository.findById(10L)).thenReturn(Optional.of(consulta));

        assertThatThrownBy(() -> prescripcionService.emitirPrescripcion(req, "dr.fernandez"))
                .isInstanceOf(AccesoProhibidoException.class)
                .extracting("codigo")
                .isEqualTo("PROFESIONAL_NO_ASIGNADO");
    }

    @Test
    @DisplayName("Rechaza emitir receta con 409 si el medicamento tiene alerta activa")
    void rechazaMedicamentoConAlerta() {
        PrescripcionRequest req = new PrescripcionRequest(10L, "CLOP-75", 28, 28, "1 por dia");

        when(consultaRepository.findById(10L)).thenReturn(Optional.of(consulta));
        when(farmaciaClient.consultarAptitud("CLOP-75")).thenReturn(AptitudResultado.noApto("Retiro Sanitario Class II"));

        assertThatThrownBy(() -> prescripcionService.emitirPrescripcion(req, "dr.gomez"))
                .isInstanceOf(ReglaNegocioVioladaException.class)
                .extracting("codigo")
                .isEqualTo("ALERTA_SANITARIA_ACTIVA");
    }

    @Test
    @DisplayName("Transiciona de EMITIDA a DISPENSADA cuando ms-farmacia notifica")
    void notificacionDispensadaExitosa() {
        Prescripcion p = new Prescripcion();
        p.setId(500L);
        p.setEstado(EstadoPrescripcion.EMITIDA);
        p.setValidacionFarmacia(EstadoValidacionFarmacia.PENDIENTE);

        UUID solId = UUID.randomUUID();
        ActualizarEstadoPrescripcionRequest req = new ActualizarEstadoPrescripcionRequest(
                EstadoPrescripcion.DISPENSADA, solId, 1058L, "Entrega ventanilla");

        when(prescripcionRepository.findByIdForUpdate(500L)).thenReturn(Optional.of(p));
        when(prescripcionRepository.save(any(Prescripcion.class))).thenAnswer(inv -> inv.getArgument(0));

        EstadoPrescripcionActualizadoDTO res = prescripcionService.actualizarEstadoDesdeFarmacia(500L, req);

        assertThat(res.estado()).isEqualTo(EstadoPrescripcion.DISPENSADA);
        assertThat(res.validacionFarmacia()).isEqualTo(EstadoValidacionFarmacia.VERIFICADA);
        assertThat(res.dispensacionId()).isEqualTo(1058L);
    }

    @Test
    @DisplayName("Idempotencia: responde 200 OK sin alterar si ya estaba DISPENSADA")
    void notificacionDispensadaIdempotente() {
        Prescripcion p = new Prescripcion();
        p.setId(500L);
        p.setEstado(EstadoPrescripcion.DISPENSADA);
        p.setValidacionFarmacia(EstadoValidacionFarmacia.VERIFICADA);
        p.setDispensacionIdRemota(1058L);

        ActualizarEstadoPrescripcionRequest req = new ActualizarEstadoPrescripcionRequest(
                EstadoPrescripcion.DISPENSADA, UUID.randomUUID(), 1058L, "Reintento");

        when(prescripcionRepository.findByIdForUpdate(500L)).thenReturn(Optional.of(p));

        EstadoPrescripcionActualizadoDTO res = prescripcionService.actualizarEstadoDesdeFarmacia(500L, req);

        assertThat(res.estado()).isEqualTo(EstadoPrescripcion.DISPENSADA);
    }

    @Test
    @DisplayName("Rechaza anular receta con 409 si ya fue DISPENSADA")
    void rechazaAnularRecetaDispensada() {
        Prescripcion p = new Prescripcion();
        p.setId(500L);
        p.setEstado(EstadoPrescripcion.DISPENSADA);

        when(prescripcionRepository.findByIdForUpdate(500L)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> prescripcionService.anularPrescripcion(500L, null))
                .isInstanceOf(ReglaNegocioVioladaException.class)
                .extracting("codigo")
                .isEqualTo("TRANSICION_INVALIDA");
    }
}
