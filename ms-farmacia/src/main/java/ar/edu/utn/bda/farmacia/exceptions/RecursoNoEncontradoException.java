package ar.edu.utn.bda.farmacia.exceptions;

public class RecursoNoEncontradoException extends RuntimeException {
    public RecursoNoEncontradoException(String message) { super(message); }
    public RecursoNoEncontradoException(String message, Throwable cause) { super(message, cause); }
}
