package ar.edu.utn.bda.atencion.repositories;

import ar.edu.utn.bda.atencion.models.Consulta;
import ar.edu.utn.bda.atencion.models.EstadoTurno;
import ar.edu.utn.bda.atencion.models.Paciente;
import ar.edu.utn.bda.atencion.models.Profesional;
import ar.edu.utn.bda.atencion.models.Turno;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.TestPropertySource;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class TurnoRepositoryIntegrationTest {

    @Autowired
    private TurnoRepository turnoRepository;

    @Autowired
    private ConsultaRepository consultaRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Paciente paciente;
    private Profesional profesional1;
    private Profesional profesional2;

    @BeforeEach
    void setUp() {
        paciente = new Paciente();
        paciente.setDni("30111222");
        paciente.setNombreCompleto("Juan Perez");
        paciente.setFechaNacimiento(LocalDate.of(1985, 3, 14));
        entityManager.persist(paciente);

        profesional1 = new Profesional();
        profesional1.setMatricula("MP-1001");
        profesional1.setNombreCompleto("Dra. Ana Gomez");
        profesional1.setEspecialidad("Clinica Medica");
        profesional1.setHabilitado(true);
        entityManager.persist(profesional1);

        profesional2 = new Profesional();
        profesional2.setMatricula("MP-1002");
        profesional2.setNombreCompleto("Dr. Luis Fernandez");
        profesional2.setEspecialidad("Pediatria");
        profesional2.setHabilitado(true);
        entityManager.persist(profesional2);

        entityManager.flush();
    }

    @Test
    @DisplayName("DB Test: Detecta superposicion de intervalos segun regla I1 < F2 y F1 > I2")
    void validaSuperposicionEnBaseDeDatos() {
        // Turno existente: [09:00, 09:30)
        LocalDateTime t1Inicio = LocalDateTime.of(2030, 3, 4, 9, 0);
        Turno t1 = Turno.programar(paciente, profesional1, t1Inicio, 30);
        turnoRepository.save(t1);
        entityManager.flush();

        // Caso 1: Solapamiento parcial [09:15, 09:45) -> debe detectar superposición
        boolean casoParcial = turnoRepository.existeSuperposicion(
                profesional1.getId(),
                LocalDateTime.of(2030, 3, 4, 9, 15),
                LocalDateTime.of(2030, 3, 4, 9, 45),
                EstadoTurno.CANCELADO);
        assertThat(casoParcial).isTrue();

        // Caso 2: Mismo horario exacto [09:00, 09:30) -> debe detectar superposición
        boolean casoIdentico = turnoRepository.existeSuperposicion(
                profesional1.getId(),
                t1Inicio,
                t1Inicio.plusMinutes(30),
                EstadoTurno.CANCELADO);
        assertThat(casoIdentico).isTrue();

        // Caso 3: Turno adyacente [09:30, 10:00) -> NO se intersecta (permitido)
        boolean casoAdyacente = turnoRepository.existeSuperposicion(
                profesional1.getId(),
                LocalDateTime.of(2030, 3, 4, 9, 30),
                LocalDateTime.of(2030, 3, 4, 10, 0),
                EstadoTurno.CANCELADO);
        assertThat(casoAdyacente).isFalse();

        // Caso 4: Mismo horario pero con OTRO profesional -> NO se intersecta (permitido)
        boolean casoOtroProfesional = turnoRepository.existeSuperposicion(
                profesional2.getId(),
                t1Inicio,
                t1Inicio.plusMinutes(30),
                EstadoTurno.CANCELADO);
        assertThat(casoOtroProfesional).isFalse();
    }

    @Test
    @DisplayName("DB Test: Turno CANCELADO no bloquea la agenda")
    void turnoCanceladoNoBloqueaAgenda() {
        LocalDateTime t1Inicio = LocalDateTime.of(2030, 3, 4, 9, 0);
        Turno t1 = Turno.programar(paciente, profesional1, t1Inicio, 30);
        t1.setEstado(EstadoTurno.CANCELADO);
        turnoRepository.save(t1);
        entityManager.flush();

        // Mismo horario pero el turno previo está cancelado -> permitido
        boolean superpuesto = turnoRepository.existeSuperposicion(
                profesional1.getId(),
                t1Inicio,
                t1Inicio.plusMinutes(30),
                EstadoTurno.CANCELADO);
        assertThat(superpuesto).isFalse();
    }

    @Test
    @DisplayName("DB Test: Persiste consulta vinculada 1:1 al turno")
    void persisteConsultaVinculadaAlTurno() {
        Turno t = Turno.programar(paciente, profesional1, LocalDateTime.now(), 30);
        t.setEstado(EstadoTurno.ATENDIDO);
        turnoRepository.save(t);

        Consulta c = new Consulta();
        c.setTurno(t);
        c.setFechaHora(LocalDateTime.now());
        c.setDiagnosticoObservaciones("Control rutinario sin anomalías.");
        consultaRepository.save(c);
        entityManager.flush();

        assertThat(consultaRepository.existsByTurnoId(t.getId())).isTrue();
    }
}
