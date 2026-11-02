package ar.edu.utn.bda.farmacia.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * Se usa el cliente HTTP del JDK (no HttpURLConnection) porque este Ãºltimo no soporta el mÃ©todo PATCH,
 * requerido por PATCH /api/atencion/prescripciones/{id}/estado.
 */
@Configuration
public class RestClientConfig {

    private final long connectMs;
    private final long readMs;

    public RestClientConfig(@Value("${app.http.connect-timeout-ms:3000}") long connectMs,
                            @Value("${app.http.read-timeout-ms:5000}") long readMs) {
        this.connectMs = connectMs;
        this.readMs = readMs;
    }

    private JdkClientHttpRequestFactory factory() {
        HttpClient client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofMillis(connectMs))
                .build();
        JdkClientHttpRequestFactory f = new JdkClientHttpRequestFactory(client);
        f.setReadTimeout(Duration.ofMillis(readMs));
        return f;
    }

    @Bean
    public RestClient atencionRestClient(@Value("${app.service.atencion.url}") String baseUrl) {
        return RestClient.builder().baseUrl(baseUrl).requestFactory(factory()).build();
    }

    @Bean
    public RestClient openFdaRestClient() {
        return RestClient.builder().requestFactory(factory()).build();
    }

    @Bean
    public RestClient tokenRestClient() {
        return RestClient.builder().requestFactory(factory()).build();
    }
}
