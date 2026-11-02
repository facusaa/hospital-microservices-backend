package ar.edu.utn.bda.farmacia.services;

import ar.edu.utn.bda.farmacia.dto.RecallFda;
import ar.edu.utn.bda.farmacia.dto.ResultadoFda;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Cliente de OpenFDA Drug Enforcement.
 * - HTTP 404 ("No matches found!") => Ã©xito sin alertas.
 * - Cualquier error de red / 5xx / respuesta inesperada => ResultadoFda.error (nunca se interpreta como "sin alertas").
 */
@Component
public class OpenFdaClient {
    private final RestClient rest;
    private final String baseUrl;
    private final String apiKey;

    public OpenFdaClient(@Qualifier("openFdaRestClient") RestClient rest,
                         @Value("${app.openfda.base-url}") String baseUrl,
                         @Value("${app.openfda.api-key:}") String apiKey) {
        this.rest = rest;
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
    }

    public ResultadoFda consultar(String terminoBusqueda) {
        String uri = baseUrl
                + "?search=product_description:%22" + enc(terminoBusqueda) + "%22+AND+status:%22Ongoing%22"
                + "&limit=20"
                + (apiKey == null || apiKey.isBlank() ? "" : "&api_key=" + enc(apiKey));
        try {
            return rest.get().uri(URI.create(uri)).accept(MediaType.APPLICATION_JSON)
                    .exchange((req, res) -> {
                        int s = res.getStatusCode().value();
                        if (s == 404) return ResultadoFda.sinAlertas();
                        if (s == 200) {
                            JsonNode root = res.bodyTo(JsonNode.class);
                            return ResultadoFda.conRecalls(parsear(root));
                        }
                        return ResultadoFda.error("OpenFDA respondiÃ³ HTTP " + s);
                    });
        } catch (RuntimeException e) {
            return ResultadoFda.error("Error de comunicaciÃ³n con OpenFDA: " + e.getMessage());
        }
    }

    private List<RecallFda> parsear(JsonNode root) {
        List<RecallFda> out = new ArrayList<>();
        if (root == null) return out;
        for (JsonNode n : root.path("results")) {
            out.add(new RecallFda(
                    n.path("recall_number").asText(null),
                    n.path("classification").asText(null),
                    n.path("status").asText(null),
                    n.path("product_description").asText(null),
                    n.path("reason_for_recall").asText(null),
                    n.path("code_info").asText(null),
                    n.path("report_date").asText(null)));
        }
        return out;
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
