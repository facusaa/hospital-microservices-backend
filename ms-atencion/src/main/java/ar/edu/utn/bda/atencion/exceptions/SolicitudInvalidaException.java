package ar.edu.utn.bda.atencion.exceptions;

public class SolicitudInvalidaException extends RuntimeException {

    private final String tipo;
    private final String codigo;

    public SolicitudInvalidaException(String tipo, String codigo, String mensaje) {
        super(mensaje);
        this.tipo = tipo;
        this.codigo = codigo;
    }

    public static SolicitudInvalidaException validacion(String codigo, String mensaje) {
        return new SolicitudInvalidaException("validacion", codigo, mensaje);
    }

    public static SolicitudInvalidaException medicamentoInexistente(String medicamentoCodigo) {
        return new SolicitudInvalidaException(
                "medicamento-inexistente",
                "MEDICAMENTO_INEXISTENTE",
                "El código de medicamento '" + medicamentoCodigo + "' no existe en el catálogo hospitalario.");
    }

    public String getTipo() {
        return tipo;
    }

    public String getCodigo() {
        return codigo;
    }
}
