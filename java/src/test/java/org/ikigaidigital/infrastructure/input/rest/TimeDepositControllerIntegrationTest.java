package org.ikigaidigital.infrastructure.input.rest;

import org.ikigaidigital.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.context.annotation.Import;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.time.LocalDate;

import static org.ikigaidigital.DatabaseTestSupport.clean;
import static org.ikigaidigital.DatabaseTestSupport.insertTimeDeposit;
import static org.ikigaidigital.DatabaseTestSupport.insertWithdrawal;

/**
 * Full stack: HTTP -> controller -> query handler -> persistence -> Postgres.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@Import(TestcontainersConfiguration.class)
class TimeDepositControllerIntegrationTest {

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private DatabaseClient db;

    @BeforeEach
    void setUp() {
        clean(db);
    }

    @Test
    void getReturnsAllTimeDepositsWithTheRequiredSchema() {
        insertTimeDeposit(db, 1, "basic", "10000.00", 31);
        insertTimeDeposit(db, 2, "premium", "20000.00", 46);
        insertWithdrawal(db, 1, 2, "500.00", LocalDate.of(2026, 9, 20));

        webTestClient.get().uri("/api/time-deposits")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[0].id").isEqualTo(1)
                .jsonPath("$[0].planType").isEqualTo("basic")
                .jsonPath("$[0].balance").isEqualTo(10000.00)
                .jsonPath("$[0].days").isEqualTo(31)
                .jsonPath("$[0].withdrawals").isEmpty()
                .jsonPath("$[1].id").isEqualTo(2)
                .jsonPath("$[1].withdrawals.length()").isEqualTo(1)
                .jsonPath("$[1].withdrawals[0].id").isEqualTo(1)
                .jsonPath("$[1].withdrawals[0].amount").isEqualTo(500.00)
                .jsonPath("$[1].withdrawals[0].date").isEqualTo("2026-09-20")
                // withdrawals are nested under their deposit; the foreign key is not exposed
                .jsonPath("$[1].withdrawals[0].timeDepositId").doesNotExist();
    }

    @Test
    void getReturnsAnEmptyListWhenThereAreNoTimeDeposits() {
        webTestClient.get().uri("/api/time-deposits")
                .exchange()
                .expectStatus().isOk()
                .expectBody().json("[]");
    }
}
