package ar.edu.utn.bda.atencion.services;

import ar.edu.utn.bda.atencion.dto.CambioEstadoTurnoRequest;
import ar.edu.utn.bda.atencion.dto.TurnoRequest;
import ar.edu.utn.bda.atencion.dto.TurnoResponse;
import ar.edu.utn.bda.atencion.exceptions.AccesoProhibidoException;
import ar.edu.utn.bda.atencion.exceptions.ReglaNegocioVioladaException;
import ar.edu.utn.bda.atencion.models.EstadoTurno;
import ar.edu.utn.bda.atencion.models.Paciente;
import ar.edu.utn.bda.atencion.models.Profesional;
import ar.edu.utn.bda.atencion.models.Turno;
import ar.edu.utn.bda.atencion.repositories.PacienteRepository;
import ar.edu.utn.bda.atencion.repositories.ProfesionalRepository;
import ar.edu.utn.bda.atencion.repositories.TurnoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TurnoServiceTest {

    @Mock
    private TurnoRepository turnoRepository;

    @Mock
    private PacienteRepository pacienteRepository;

    @Mock
    private ProfesionalRepository profesionalRepository;

    @InjectMocks
    private TurnoService turnoService;

    private Paciente paciente;
    private Profesional profesional;

    @BeforeEach
    void setUp() {
        paciente = new Paciente();
        paciente.setId(1L);
        paciente.setDni("30111222");
        paciente.setNombreCompleto("Juan Perez");
        paciente.setFechaNacimiento(LocalDate.of(1985, 3, 14));

        profesional = new Profesional();
        profesional.setId(1L);
        profesional.setMatricula("MP-1001");
        profesional.setNombreCompleto("Dra. Ana Gomez");
        profesional.setEspecialidad("Clinica Medica");
        profesional.setHabilitado(true);
    }

    @Test
    @DisplayName("Programa turno exitosamente cuando no hay superposicion")
    void programarTurnoExitoso() {
        LocalDateTime inicio = LocalDateTime.of(2030, 3, 4, 9, 0);
        LocalDateTime fin = inicio.plusMinutes(30);
        TurnoRequest req = new TurnoRequest(1L, 1L, inicio, 30);

        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));
        when(profesionalRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(profesional));
        when(turnoRepository.existeSuperposicion(1L, inicio, fin, EstadoTurno.CANCELADO)).thenReturn(false);
        when(turnoRepository.save(any(Turno.class))).thenAnswer(inv -> {
            Turno t = inv.getArgument(0);
            t.setId(100L);
            return t;
        });

        TurnoResponse resp = turnoService.programarTurno(req);

        assertThat(resp).isNotNull();
        assertThat(resp.turnoId()).isEqualTo(100L);
        assertThat(resp.estado()).isEqualTo(EstadoTurno.PROGRAMADO);
        assertThat(resp.fechaHoraFin()).isEqualTo(fin);
        verify(turnoRepository).save(any(Turno.class));
    }

    @Test
    @DisplayName("Rechaza programar turno con 409 cuando se detecta superposicion de horario")
    void rechazaTurnoSuperpuesto() {
        LocalDateTime inicio = LocalDateTime.of(2030, 3, 4, 9, 15);
        LocalDateTime fin = inicio.plusMinutes(30);
        TurnoRequest req = new TurnoRequest(1L, 1L, inicio, 30);

        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));
        when(profesionalRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(profesional));
        when(turnoRepository.existeSuperposicion(1L, inicio, fin, EstadoTurno.CANCELADO)).thenReturn(true);

        assertThatThrownBy(() -> turnoService.programarTurno(req))
                .isInstanceOf(ReglaNegocioVioladaException.class)
                .hasMessageContaining("intervalo seleccionado")
                .extracting("codigo")
                .isEqualTo("TURNO_SUPERPUESTO");
    }

    @Test
    @DisplayName("Rechaza programar turno con 403 cuando el profesional no esta habilitado")
    void rechazaProfesionalNoHabilitado() {
        profesional.setHabilitado(false);
        LocalDateTime inicio = LocalDateTime.of(2030, 3, 4, 9, 0);
        TurnoRequest req = new TurnoRequest(1L, 1L, inicio, 30);

        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));
        when(profesionalRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(profesional));

        assertThatThrownBy(() -> turnoService.programarTurno(req))
                .isInstanceOf(AccesoProhibidoException.class)
                .extracting("codigo")
                .isEqualTo("PROFESIONAL_NO_HABILITADO");
    }

    @Test
    @DisplayName("Permite cancelar un turno en estado PROGRAMADO")
    void cancelaTurnoProgramado() {
        Turno turno = Turno.programar(paciente, profesional, LocalDateTime.now(), 30);
        turno.setId(10L);

        when(turnoRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(turno));
        when(turnoRepository.save(any(Turno.class))).thenAnswer(inv -> inv.getArgument(0));

        TurnoResponse resp = turnoService.cambiarEstado(10L, new CambioEstadoTurnoRequest(EstadoTurno.CANCELADO));

        assertThat(resp.estado()).isEqualTo(EstadoTurno.CANCELADO);
    }
}
