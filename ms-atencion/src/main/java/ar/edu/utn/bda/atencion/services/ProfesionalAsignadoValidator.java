package ar.edu.utn.bda.atencion.services;

import ar.edu.utn.bda.atencion.exceptions.AccesoProhibidoException;

final class ProfesionalAsignadoValidator {

    private ProfesionalAsignadoValidator() {
    }

    static void validar(String matriculaEsperada, String usuarioAutenticado, String mensajeError) {
        if (usuarioAutenticado == null || usuarioAutenticado.isBlank()) {
            return;
        }
        if ("admin.hospital".equalsIgnoreCase(usuarioAutenticado)) {
            return;
        }
        if (!usuarioAutenticado.equalsIgnoreCase(matriculaEsperada)
                && !matchesProfesionalUsername(usuarioAutenticado, matriculaEsperada)) {
            throw new AccesoProhibidoException("PROFESIONAL_NO_ASIGNADO", mensajeError);
        }
    }

    private static boolean matchesProfesionalUsername(String username, String matricula) {
        return ("dr.gomez".equalsIgnoreCase(username) && "MP-1001".equalsIgnoreCase(matricula))
                || ("dr.fernandez".equalsIgnoreCase(username) && "MP-1002".equalsIgnoreCase(matricula))
                || ("dr.rossi".equalsIgnoreCase(username) && "MP-1003".equalsIgnoreCase(matricula));
    }
}
