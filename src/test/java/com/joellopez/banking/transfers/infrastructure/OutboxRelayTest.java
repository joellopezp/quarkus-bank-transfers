package com.joellopez.banking.transfers.infrastructure;

import static io.restassured.RestAssured.given;
import static org.awaitility.Awaitility.await;

import com.joellopez.banking.transfers.infrastructure.persistence.OutboxEventEntity;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;

@QuarkusTest
class OutboxRelayTest {

    @Inject
    TestData data;

    @Test
    @TestSecurity(user = "alice", roles = "customer")
    void transfer_event_is_written_to_outbox_and_published_to_kafka() {
        String from = data.account("alice", "500");
        String to = data.account("bob", "0");

        String transferId = given().contentType(ContentType.JSON).header("Idempotency-Key", UUID.randomUUID().toString())
                .body("""
                        {"sourceAccountId":"%s","targetAccountId":"%s","amount":50,"currency":"PEN"}"""
                        .formatted(from, to))
                .when().post("/transfers")
                .then().statusCode(201).extract().path("transferId");

        await().atMost(Duration.ofSeconds(30)).until(() -> QuarkusTransaction.requiringNew().call(() -> {
            OutboxEventEntity event = OutboxEventEntity.find("aggregateId", transferId).firstResult();
            return event != null && event.publishedAt != null;
        }));
    }
}
