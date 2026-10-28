package ar.edu.utn.bda.atencion.services;

public record AptitudResultado(Tipo tipo, String motivo) {

    public enum Tipo {
        APTO,
        NO_APTO,
        INEXISTENTE,
        NO_CONCLUYENTE
    }

    public static AptitudResultado apto() {
        return new AptitudResultado(Tipo.APTO, null);
    }

    public static AptitudResultado noApto(String motivo) {
        return new AptitudResultado(Tipo.NO_APTO, motivo);
    }

    public static AptitudResultado inexistente() {
        return new AptitudResultado(Tipo.INEXISTENTE, null);
    }

    public static AptitudResultado noConcluyente(String motivo) {
        return new AptitudResultado(Tipo.NO_CONCLUYENTE, motivo);
    }
}
