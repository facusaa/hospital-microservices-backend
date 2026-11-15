package ar.edu.utn.bda.atencion.exceptions;

/** Violación de una regla de negocio o transición de estado inválida. Se mapea a HTTP 409. */
public class ReglaNegocioVioladaException extends RuntimeException {

    private final String codigo;

    public ReglaNegocioVioladaException(String codigo, String mensaje) {
        super(mensaje);
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}
