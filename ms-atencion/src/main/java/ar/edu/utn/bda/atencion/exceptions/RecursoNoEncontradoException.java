package ar.edu.utn.bda.atencion.exceptions;

/** Se mapea a HTTP 404. */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
