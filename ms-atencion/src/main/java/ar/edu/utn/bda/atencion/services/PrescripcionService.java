package ar.edu.utn.bda.atencion.services;

import ar.edu.utn.bda.atencion.dto.PrescripcionRequest;
import ar.edu.utn.bda.atencion.dto.PrescripcionResponse;
import ar.edu.utn.bda.atencion.models.Consulta;
import ar.edu.utn.bda.atencion.models.Prescripcion;
import ar.edu.utn.bda.atencion.repositories.ConsultaRepository;
import ar.edu.utn.bda.atencion.repositories.PrescripcionRepository;
import ar.edu.utn.bda.common.dto.ActualizarEstadoPrescripcionRequest;
import ar.edu.utn.bda.common.dto.EstadoPrescripcionActualizadoDTO;
import ar.edu.utn.bda.common.enums.EstadoPrescripcion;
import ar.edu.utn.bda.common.enums.EstadoValidacionFarmacia;
import ar.edu.utn.bda.common.exception.RecursoNoEncontradoException;
import ar.edu.utn.bda.common.exception.ReglaNegocioVioladaException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class PrescripcionService {

    private final PrescripcionRepository prescripcionRepository;
    private final ConsultaRepository consultaRepository;
    private final FarmaciaClient farmaciaClient;
    private final Clock clock;

    public PrescripcionService(PrescripcionRepository prescripcionRepository,
                               ConsultaRepository consultaRepository,
                               FarmaciaClient farmaciaClient,
                               Clock clock) {
        this.prescripcionRepository = prescripcionRepository;
        this.consultaRepository = consultaRepository;
        this.farmaciaClient = farmaciaClient;
        this.clock = clock;
    }

    @Transactional
    public PrescripcionResponse emitirPrescripcion(PrescripcionRequest req, Jwt jwt) {
        Consulta consulta = consultaRepository.findById(req.consultaId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró la consulta con ID " + req.consultaId()));

        if (!consulta.getTurno().getProfesional().isHabilitado()) {
            throw new AccesoProhibidoException(
                    "PROFESIONAL_NO_HABILITADO",
                    "El profesional que atendió la consulta no se encuentra habilitado para emitir recetas.");
        }

        if (jwt != null) {
            validarProfesionalAsignado(consulta.getTurno().getProfesional().getMatricula(), jwt);
        }

        AptitudResultado resultadoAptitud = farmaciaClient.consultarAptitud(req.medicamentoCodigo());

        if (resultadoAptitud.tipo() == AptitudResultado.Tipo.INEXISTENTE) {
            throw SolicitudInvalidaException.medicamentoInexistente(req.medicamentoCodigo());
        }

        if (resultadoAptitud.tipo() == AptitudResultado.Tipo.NO_APTO) {
            throw new ReglaNegocioVioladaException(
                    "ALERTA_SANITARIA_ACTIVA",
                    "El medicamento " + req.medicamentoCodigo() + " posee una alerta sanitaria activa ("
                            + resultadoAptitud.motivo() + ") y no puede prescribirse.");
        }

        EstadoValidacionFarmacia validacion;
        String advertencia = null;

        if (resultadoAptitud.tipo() == AptitudResultado.Tipo.APTO) {
            validacion = EstadoValidacionFarmacia.VERIFICADA;
        } else {
            validacion = EstadoValidacionFarmacia.PENDIENTE;
            advertencia = "ms-farmacia no pudo validar la aptitud sanitaria (" + resultadoAptitud.motivo()
                    + "). La verificación sanitaria se realizará de forma diferida en la farmacia antes de la dispensación.";
        }

        Prescripcion prescripcion = new Prescripcion();
        prescripcion.setConsulta(consulta);
        prescripcion.setMedicamentoCodigo(req.medicamentoCodigo());
        prescripcion.setCantidadIndicada(req.cantidadIndicada());
        prescripcion.setDuracionDias(req.duracionDias());
        prescripcion.setPosologia(req.posologia());
        prescripcion.setFechaEmision(LocalDateTime.now(clock));
        prescripcion.setEstado(EstadoPrescripcion.EMITIDA);
        prescripcion.setValidacionFarmacia(validacion);

        Prescripcion guardada = prescripcionRepository.save(prescripcion);
        return PrescripcionResponse.from(guardada, advertencia);
    }

    @Transactional(readOnly = true)
    public PrescripcionResponse obtenerPorId(Long id) {
        Prescripcion p = prescripcionRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró la prescripción con ID " + id));
        return PrescripcionResponse.from(p, null);
    }

    @Transactional
    public PrescripcionResponse anularPrescripcion(Long id, Jwt jwt) {
        Prescripcion p = prescripcionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró la prescripción con ID " + id));

        if (p.getEstado() == EstadoPrescripcion.DISPENSADA) {
            throw new ReglaNegocioVioladaException(
                    "TRANSICION_INVALIDA",
                    "No se puede anular una prescripción que ya fue DISPENSADA.");
        }

        if (p.getEstado() == EstadoPrescripcion.ANULADA) {
            return PrescripcionResponse.from(p, null);
        }

        if (jwt != null) {
            validarProfesionalAsignado(p.getConsulta().getTurno().getProfesional().getMatricula(), jwt);
        }

        p.setEstado(EstadoPrescripcion.ANULADA);
        p.setFechaActualizacion(LocalDateTime.now(clock));
        Prescripcion actualizada = prescripcionRepository.save(p);
        return PrescripcionResponse.from(actualizada, null);
    }

    @Transactional
    public EstadoPrescripcionActualizadoDTO actualizarEstadoDesdeFarmacia(Long id, ActualizarEstadoPrescripcionRequest req) {
        Prescripcion p = prescripcionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró la prescripción con ID " + id));

        if (req.nuevoEstado() == EstadoPrescripcion.EMITIDA) {
            throw SolicitudInvalidaException.validacion(
                    "ESTADO_DESTINO_INVALIDO",
                    "La farmacia solo puede transicionar prescripciones a DISPENSADA o ANULADA.");
        }

        if (p.getEstado() == EstadoPrescripcion.DISPENSADA) {
            if (req.nuevoEstado() == EstadoPrescripcion.DISPENSADA) {
                return new EstadoPrescripcionActualizadoDTO(
                        p.getId(),
                        p.getEstado(),
                        p.getValidacionFarmacia(),
                        p.getDispensacionIdRemota(),
                        p.getFechaActualizacion());
            } else {
                throw new ReglaNegocioVioladaException(
                        "PRESCRIPCION_YA_DISPENSADA",
                        "La prescripción ya se encuentra DISPENSADA y no puede ser anulada por una notificación posterior.");
            }
        }

        if (p.getEstado() == EstadoPrescripcion.ANULADA) {
            if (req.nuevoEstado() == EstadoPrescripcion.ANULADA) {
                return new EstadoPrescripcionActualizadoDTO(
                        p.getId(),
                        p.getEstado(),
                        p.getValidacionFarmacia(),
                        p.getDispensacionIdRemota(),
                        p.getFechaActualizacion());
            } else {
                throw new ReglaNegocioVioladaException(
                        "TRANSICION_INVALIDA",
                        "Una prescripción ANULADA no puede pasar a DISPENSADA.");
            }
        }

        // Estado actual: EMITIDA
        p.setEstado(req.nuevoEstado());
        if (req.nuevoEstado() == EstadoPrescripcion.DISPENSADA) {
            p.setValidacionFarmacia(EstadoValidacionFarmacia.VERIFICADA);
            p.setDispensacionIdRemota(req.dispensacionId());
        }
        p.setUltimaSolicitudId(req.solicitudId());
        p.setFechaActualizacion(LocalDateTime.now(clock));

        Prescripcion guardada = prescripcionRepository.save(p);
        return new EstadoPrescripcionActualizadoDTO(
                guardada.getId(),
                guardada.getEstado(),
                guardada.getValidacionFarmacia(),
                guardada.getDispensacionIdRemota(),
                guardada.getFechaActualizacion());
    }

    private void validarProfesionalAsignado(String matriculaEsperada, Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        if (username != null && !username.isBlank()) {
            if ("admin.hospital".equalsIgnoreCase(username)) {
                return;
            }
            if (!username.equalsIgnoreCase(matriculaEsperada)) {
                if (!matchesProfesionalUsername(username, matriculaEsperada)) {
                    throw new AccesoProhibidoException(
                            "PROFESIONAL_NO_ASIGNADO",
                            "Solo el profesional asignado (" + matriculaEsperada + ") puede realizar esta acción sobre la prescripción.");
                }
            }
        }
    }

    private boolean matchesProfesionalUsername(String username, String matricula) {
        if ("dr.gomez".equalsIgnoreCase(username) && "MP-1001".equalsIgnoreCase(matricula)) return true;
        if ("dr.fernandez".equalsIgnoreCase(username) && "MP-1002".equalsIgnoreCase(matricula)) return true;
        if ("dr.rossi".equalsIgnoreCase(username) && "MP-1003".equalsIgnoreCase(matricula)) return true;
        return false;
    }
}
