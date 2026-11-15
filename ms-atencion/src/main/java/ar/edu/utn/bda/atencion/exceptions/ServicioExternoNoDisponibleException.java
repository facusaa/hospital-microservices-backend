package ar.edu.utn.bda.atencion.exceptions;

/** Dependencia caída o sin información fiable. Se mapea a HTTP 503. */
public class ServicioExternoNoDisponibleException extends RuntimeException {

    private final String codigo;

    public ServicioExternoNoDisponibleException(String codigo, String mensaje) {
        super(mensaje);
        this.codigo = codigo;
    }

    public ServicioExternoNoDisponibleException(String codigo, String mensaje, Throwable causa) {
        super(mensaje, causa);
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}
