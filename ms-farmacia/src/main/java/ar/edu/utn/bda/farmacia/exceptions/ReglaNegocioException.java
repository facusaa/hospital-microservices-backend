package ar.edu.utn.bda.farmacia.exceptions;

public class ReglaNegocioException extends RuntimeException {
    public ReglaNegocioException(String message) { super(message); }
    public ReglaNegocioException(String message, Throwable cause) { super(message, cause); }
}
