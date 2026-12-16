package br.com.alexsoares.gestaoeventos.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI gestaoEventosOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Gestão de Eventos API")
                        .description("API REST para cadastro, consulta, atualização e exclusão lógica de eventos.")
                        .version("v1"));
    }
}
