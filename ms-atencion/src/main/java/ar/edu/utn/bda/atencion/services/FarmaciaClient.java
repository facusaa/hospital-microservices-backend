package ar.edu.utn.bda.atencion.services;

import ar.edu.utn.bda.atencion.config.AppProperties;
import ar.edu.utn.bda.common.dto.AptitudMedicamentoDTO;
import ar.edu.utn.bda.common.exception.ServicioExternoNoDisponibleException;
import ar.edu.utn.bda.common.http.HttpHeadersConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class FarmaciaClient {

    private static final Logger log = LoggerFactory.getLogger(FarmaciaClient.class);

    private final RestClient restClient;
    private final AppProperties props;
    private final ServiceTokenProvider tokenProvider;

    public FarmaciaClient(RestClient restClient, AppProperties props, ServiceTokenProvider tokenProvider) {
        this.restClient = restClient;
        this.props = props;
        this.tokenProvider = tokenProvider;
    }

    public AptitudResultado consultarAptitud(String medicamentoCodigo) {
        if (props.service() == null || props.service().farmaciaUrl() == null) {
            log.warn("URL de ms-farmacia no configurada, activando fallback.");
            return AptitudResultado.noConcluyente("URL de ms-farmacia no configurada.");
        }

        try {
            String token = tokenProvider.obtenerToken();
            RestClient.RequestHeadersSpec<?> spec = restClient.get()
                    .uri(props.service().farmaciaUrl() + "/api/farmacia/medicamentos/{codigo}/aptitud", medicamentoCodigo)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token);

            String correlationId = MDC.get("correlationId");
            if (correlationId != null) {
                spec = spec.header(HttpHeadersConstants.CORRELATION_ID, correlationId);
            }

            return spec.exchange((request, response) -> {
                int status = response.getStatusCode().value();
                if (status == 200) {
                    AptitudMedicamentoDTO dto = response.bodyTo(AptitudMedicamentoDTO.class);
                    if (dto == null) {
                        return AptitudResultado.noConcluyente("Respuesta vacía de ms-farmacia.");
                    }
                    return dto.apto() ? AptitudResultado.apto() : AptitudResultado.noApto(dto.motivo());
                }
                if (status == 404) {
                    return AptitudResultado.inexistente();
                }
                if (status == 500 || status == 502 || status == 503 || status == 504) {
                    return AptitudResultado.noConcluyente("ms-farmacia respondió HTTP " + status + ".");
                }
                throw new ServicioExternoNoDisponibleException(
                        "INTEGRACION_INESPERADA",
                        "ms-farmacia respondió HTTP " + status + " al consultar la aptitud del medicamento.");
            });
        } catch (ServiceTokenProvider.TokenNoDisponibleException | RestClientException e) {
            log.warn("Aptitud no concluyente para '{}': {}", medicamentoCodigo, e.getMessage());
            return AptitudResultado.noConcluyente(e.getMessage());
        }
    }
}
