package com.douglas.wallet.api.config;

import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(
                        new Info()
                                .title("Wallet Service API")
                                .description("Operations to manage user wallets (create, balance, deposit, withdraw, transfer)")
                                .version("1.0.0")
                                .contact(
                                        new Contact()
                                                .name("Douglas Pereira")
                                                .email("douglas@email.com")
                                                .url("https://github.com/douglasppa"))
                                .license(
                                        new License().name("MIT License").url("https://opensource.org/licenses/MIT")))
                .externalDocs(
                        new ExternalDocumentation()
                                .description("Project Repository")
                                .url("https://github.com/douglasppa/wallet-service"));
    }
}
