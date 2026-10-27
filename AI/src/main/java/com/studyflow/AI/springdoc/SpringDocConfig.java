package com.studyflow.AI.springdoc;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SpringDocConfig {

    @Bean
    public OpenAPI customOpenAPI() {

        return new OpenAPI()
                .info(
                        new Info()
                                .title("StudyFlow AI")
                                .version("1.0")
                                .description("""
                                        API para gerenciamento de materiais de estudo,
                                        extração de texto de PDFs e geração de conteúdo com IA.
                                        """)
                                .contact(
                                        new Contact()
                                                .name("Teste user")
                                                .email("teste@email.com")
                                )
                );
    }
}