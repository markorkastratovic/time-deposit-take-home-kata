package org.ikigaidigital.infrastructure.input.rest;

import org.ikigaidigital.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Keeps the committed contract (openapi.yaml) in sync with the API generated from the code.
 * After an intended API change, regenerate it with:
 * {@code mvn test -Dtest=OpenApiContractTest -Dopenapi.update=true}
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@Import(TestcontainersConfiguration.class)
class OpenApiContractTest {

    private static final Path CONTRACT = Path.of("openapi.yaml");

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void generatedApiMatchesTheCommittedContract() throws IOException {
        String generated = webTestClient.get().uri("/v3/api-docs.yaml")
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();

        if (Boolean.getBoolean("openapi.update")) {
            Files.writeString(CONTRACT, generated, StandardCharsets.UTF_8);
        }

        assertThat(CONTRACT).as("openapi.yaml is missing; run with -Dopenapi.update=true to create it").exists();
        assertThat(normalize(generated))
                .as("The API differs from openapi.yaml. If the change is intended, regenerate it with "
                        + "mvn test -Dtest=OpenApiContractTest -Dopenapi.update=true")
                .isEqualTo(normalize(Files.readString(CONTRACT, StandardCharsets.UTF_8)));
    }

    private static String normalize(String yaml) {
        return yaml.replace("\r\n", "\n").strip();
    }
}
