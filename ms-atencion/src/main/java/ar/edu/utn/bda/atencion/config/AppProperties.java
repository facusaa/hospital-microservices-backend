package ar.edu.utn.bda.atencion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app")
public record AppProperties(Service service, OAuth2 oauth2) {

    public record Service(String farmaciaUrl, Duration timeout) {
    }

    public record OAuth2(String tokenUri, String clientId, String clientSecret) {
    }
}
