package ar.edu.utn.bda.atencion.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info().title("ms-atencion").version("1.0.0")
                        .description("Atención ambulatoria: pacientes, profesionales, turnos, consultas y prescripciones. (La autenticación JWT se gestiona en api-gateway)"));
    }
}
