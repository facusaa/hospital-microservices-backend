package ar.edu.utn.bda.farmacia.exceptions;

public class ServicioNoDisponibleException extends RuntimeException {
    public ServicioNoDisponibleException(String message) { super(message); }
    public ServicioNoDisponibleException(String message, Throwable cause) { super(message, cause); }
}
