package ar.edu.utn.bda.common.exception;

/** Violacion de una regla de negocio o transicion de estado invalida. Se mapea a HTTP 409. */
public class ReglaNegocioVioladaException extends RuntimeException {

    private final String codigo;

    public ReglaNegocioVioladaException(String codigo, String mensaje) {
        super(mensaje);
        this.codigo = codigo;
    }

    /** Identificador estable y legible por maquina (ver catalogo 8.4.1 de la especificacion). */
    public String getCodigo() {
        return codigo;
    }
}
