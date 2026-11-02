package ar.edu.utn.bda.farmacia.services;

import ar.edu.utn.bda.farmacia.dto.RecallFda;
import ar.edu.utn.bda.farmacia.models.LoteStock;
import ar.edu.utn.bda.farmacia.models.ReglasAlerta;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReglasAlertaTest {
    private RecallFda r(String clase, String status, String codeInfo) {
        return new RecallFda("D-0123-2026", clase, status, "amoxicillin", "motivo", codeInfo, "20260101");
    }

    @Test
    void impeditiva_solo_class_i_o_ii_en_curso_o_pendiente() {
        assertTrue(ReglasAlerta.esImpeditiva(r("Class I", "Ongoing", null)));
        assertTrue(ReglasAlerta.esImpeditiva(r("Class II", "Pending", null)));
        assertFalse(ReglasAlerta.esImpeditiva(r("Class III", "Ongoing", null)));
        assertFalse(ReglasAlerta.esImpeditiva(r("Class I", "Terminated", null)));
        assertFalse(ReglasAlerta.esImpeditiva(r("Class II", "Completed", null)));
    }

    @Test
    void detecta_lotes_mencionados_en_code_info() {
        LoteStock a = new LoteStock();
        a.setNumeroLote("LOT-2026-X1");
        LoteStock b = new LoteStock();
        b.setNumeroLote("LOT-OTRO");
        var m = ReglasAlerta.lotesMencionados(List.of(a, b), "Lot numbers: lot-2026-x1, exp 12/2026");
        assertEquals(List.of(a), m);
        assertTrue(ReglasAlerta.lotesMencionados(List.of(a), null).isEmpty());
    }

    @Test
    void extrae_recall_del_motivo_de_bloqueo() {
        assertTrue(ReglasAlerta.esBloqueoFda("RETIRO_FDA_LOTE: D-1-2026"));
        assertFalse(ReglasAlerta.esBloqueoFda("DETERIORO_ENVASE"));
        assertEquals("D-1-2026", ReglasAlerta.recallDe("ALERTA_PREVENTIVA_FDA: D-1-2026"));
    }
}
