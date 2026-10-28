package ar.edu.utn.bda.atencion.services;

public class AccesoProhibidoException extends RuntimeException {

    private final String codigo;

    public AccesoProhibidoException(String codigo, String mensaje) {
        super(mensaje);
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}
