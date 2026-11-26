package org.ikigaidigital.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * API metadata for the generated OpenAPI contract and Swagger UI.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI timeDepositOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("XA Bank Time Deposit API")
                        .version("1.0")
                        .description("""
                                Retrieve all time deposits with their withdrawals, and apply one month of interest \
                                to all balances.

                                Monthly interest by plan type: basic 1% per year, student 3% per year (no interest \
                                after 1 year), premium 5% per year (interest starts after 45 days). No plan earns \
                                interest in the first 30 days."""))
                // Relative server: Swagger UI "Try it out" calls whatever host/port serves the UI,
                // and the generated contract does not depend on the port the app runs on.
                .servers(List.of(new Server().url("/").description("Current host")));
    }
}
