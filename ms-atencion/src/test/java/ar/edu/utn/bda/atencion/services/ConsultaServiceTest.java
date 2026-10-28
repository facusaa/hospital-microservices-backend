package ar.edu.utn.bda.atencion.services;

import ar.edu.utn.bda.atencion.dto.ConsultaRequest;
import ar.edu.utn.bda.atencion.dto.ConsultaResponse;
import ar.edu.utn.bda.atencion.models.Consulta;
import ar.edu.utn.bda.atencion.models.EstadoTurno;
import ar.edu.utn.bda.atencion.models.Paciente;
import ar.edu.utn.bda.atencion.models.Profesional;
import ar.edu.utn.bda.atencion.models.Turno;
import ar.edu.utn.bda.atencion.repositories.ConsultaRepository;
import ar.edu.utn.bda.atencion.repositories.TurnoRepository;
import ar.edu.utn.bda.common.exception.ReglaNegocioVioladaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsultaServiceTest {

    @Mock
    private ConsultaRepository consultaRepository;

    @Mock
    private TurnoRepository turnoRepository;

    @Spy
    private Clock clock = Clock.fixed(Instant.parse("2026-10-28T10:00:00Z"), ZoneId.of("UTC"));

    @InjectMocks
    private ConsultaService consultaService;

    private Turno turno;
    private Profesional profesional;

    @BeforeEach
    void setUp() {
        Paciente paciente = new Paciente();
        paciente.setId(1L);

        profesional = new Profesional();
        profesional.setId(1L);
        profesional.setMatricula("MP-1001");
        profesional.setHabilitado(true);

        turno = Turno.programar(paciente, profesional, LocalDateTime.now(clock), 30);
        turno.setId(50L);
    }

    @Test
    @DisplayName("Registra consulta y cambia el turno a ATENDIDO de forma atómica")
    void registrarConsultaExitoso() {
        ConsultaRequest req = new ConsultaRequest(50L, "Diagnóstico faringitis aguda.");
        Jwt jwt = mock(Jwt.class);
        when(jwt.getClaimAsString("preferred_username")).thenReturn("dr.gomez");

        when(turnoRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(turno));
        when(consultaRepository.existsByTurnoId(50L)).thenReturn(false);
        when(consultaRepository.save(any(Consulta.class))).thenAnswer(inv -> {
            Consulta c = inv.getArgument(0);
            c.setId(200L);
            return c;
        });

        ConsultaResponse resp = consultaService.registrarConsulta(req, jwt);

        assertThat(resp).isNotNull();
        assertThat(resp.consultaId()).isEqualTo(200L);
        assertThat(resp.estadoTurnoActualizado()).isEqualTo(EstadoTurno.ATENDIDO);
        assertThat(turno.getEstado()).isEqualTo(EstadoTurno.ATENDIDO);
    }

    @Test
    @DisplayName("Rechaza consulta sobre turno CANCELADO con 409")
    void rechazaConsultaTurnoCancelado() {
        turno.setEstado(EstadoTurno.CANCELADO);
        ConsultaRequest req = new ConsultaRequest(50L, "Intento en turno cancelado.");

        when(turnoRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(turno));

        assertThatThrownBy(() -> consultaService.registrarConsulta(req, null))
                .isInstanceOf(ReglaNegocioVioladaException.class)
                .extracting("codigo")
                .isEqualTo("TURNO_NO_PROGRAMADO");
    }

    @Test
    @DisplayName("Rechaza registrar segunda consulta sobre turno que ya tiene consulta (1:1) con 409")
    void rechazaConsultaDuplicada() {
        ConsultaRequest req = new ConsultaRequest(50L, "Consulta duplicada.");

        when(turnoRepository.findByIdForUpdate(50L)).thenReturn(Optional.of(turno));
        when(consultaRepository.existsByTurnoId(50L)).thenReturn(true);

        assertThatThrownBy(() -> consultaService.registrarConsulta(req, null))
                .isInstanceOf(ReglaNegocioVioladaException.class)
                .extracting("codigo")
                .isEqualTo("CONSULTA_DUPLICADA");
    }
}
