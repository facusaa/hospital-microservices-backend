package ar.edu.utn.bda.farmacia.services;

public final class Texto {
    private Texto() {}

    public static String truncar(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
