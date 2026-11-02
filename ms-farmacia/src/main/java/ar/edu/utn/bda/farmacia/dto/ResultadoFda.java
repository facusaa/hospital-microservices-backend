package ar.edu.utn.bda.farmacia.dto;

import java.util.List;

/** Resultado de una consulta a OpenFDA. exito=false indica falla tÃ©cnica (nunca "sin alertas"). */
public record ResultadoFda(boolean exito, List<RecallFda> recalls, String error) {
    public static ResultadoFda sinAlertas() { return new ResultadoFda(true, List.of(), null); }
    public static ResultadoFda conRecalls(List<RecallFda> r) { return new ResultadoFda(true, r, null); }
    public static ResultadoFda error(String msg) { return new ResultadoFda(false, List.of(), msg); }
}
