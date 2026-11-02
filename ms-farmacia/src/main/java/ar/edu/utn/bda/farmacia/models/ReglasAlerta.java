package ar.edu.utn.bda.farmacia.models;

import ar.edu.utn.bda.farmacia.dto.RecallFda;

import java.util.List;

/** Reglas puras de clasificaciÃ³n de recalls de OpenFDA (secciÃ³n 4.3.3 de la especificaciÃ³n). */
public final class ReglasAlerta {
    public static final String PREFIJO_LOTE = "RETIRO_FDA_LOTE: ";
    public static final String PREFIJO_PREVENTIVO = "ALERTA_PREVENTIVA_FDA: ";

    private ReglasAlerta() {}

    /** Impeditiva: status Ongoing/Pending y clasificaciÃ³n Class I o Class II. */
    public static boolean esImpeditiva(RecallFda r) {
        String st = norm(r.status());
        String cl = norm(r.classification());
        return (st.equals("ongoing") || st.equals("pending")) && (cl.equals("class i") || cl.equals("class ii"));
    }

    /** Lotes locales cuyo nÃºmero aparece mencionado en code_info (texto no estructurado). */
    public static List<LoteStock> lotesMencionados(List<LoteStock> lotes, String codeInfo) {
        if (codeInfo == null || codeInfo.isBlank()) return List.of();
        String texto = codeInfo.toLowerCase();
        return lotes.stream().filter(l -> texto.contains(l.getNumeroLote().toLowerCase())).toList();
    }

    public static boolean esBloqueoFda(String motivo) {
        return motivo != null && (motivo.startsWith(PREFIJO_LOTE) || motivo.startsWith(PREFIJO_PREVENTIVO));
    }

    public static String recallDe(String motivo) {
        int i = motivo.indexOf(": ");
        return i < 0 ? motivo : motivo.substring(i + 2).trim();
    }

    private static String norm(String s) {
        return s == null ? "" : s.trim().toLowerCase();
    }
}
