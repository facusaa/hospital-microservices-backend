package ar.edu.utn.bda.atencion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app")
public record AppProperties(Service service) {

    public record Service(String farmaciaUrl, Duration timeout) {
    }
}
