package it.unina.sidequest.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI sideQuestOpenApi() {
        return new OpenAPI().info(new Info()
                .title("SideQuest API")
                .version("0.1.0")
                .description("API REST di SideQuest. Le operazioni riservate richiedono il cookie di sessione "
                        + "ottenuto con POST /api/auth/login."));
    }
}
