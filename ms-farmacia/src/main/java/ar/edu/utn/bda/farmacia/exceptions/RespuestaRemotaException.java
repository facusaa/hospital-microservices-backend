package ar.edu.utn.bda.farmacia.exceptions;

/** Rechazo definitivo (4xx de negocio) de otro servicio: reintentar no tiene sentido. */
public class RespuestaRemotaException extends RuntimeException {
    private final int status;

    public RespuestaRemotaException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() { return status; }
}
