package ar.edu.utn.bda.atencion;

import ar.edu.utn.bda.atencion.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class AtencionApplication {
    public static void main(String[] args) {
        SpringApplication.run(AtencionApplication.class, args);
    }
}
