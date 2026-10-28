package ar.edu.utn.bda.common.error;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import static org.assertj.core.api.Assertions.assertThat;

class ProblemDetailBuilderTest {

    @Test
    void construyeProblemDetailConCamposObligatoriosYExtensiones() {
        ProblemDetail pd = ProblemDetailBuilder.build(HttpStatus.CONFLICT, "regla-negocio",
                "Conflicto de Regla de Negocio", "Turno superpuesto", "/api/atencion/turnos",
                "TURNO_SUPERPUESTO", "cid-1");

        assertThat(pd.getStatus()).isEqualTo(409);
        assertThat(pd.getType().toString()).isEqualTo("https://hospital.bda.utn.edu.ar/errores/regla-negocio");
        assertThat(pd.getTitle()).isEqualTo("Conflicto de Regla de Negocio");
        assertThat(pd.getDetail()).isEqualTo("Turno superpuesto");
        assertThat(pd.getInstance().toString()).isEqualTo("/api/atencion/turnos");
        assertThat(pd.getProperties()).containsEntry("codigo", "TURNO_SUPERPUESTO")
                .containsEntry("correlationId", "cid-1")
                .containsKey("timestamp");
    }

    @Test
    void omiteExtensionesNulas() {
        ProblemDetail pd = ProblemDetailBuilder.build(HttpStatus.UNAUTHORIZED, "no-autenticado",
                "No autenticado", "Token ausente", null, null, null);

        assertThat(pd.getInstance()).isNull();
        assertThat(pd.getProperties()).doesNotContainKeys("codigo", "correlationId").containsKey("timestamp");
    }
}
