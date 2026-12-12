package com.joellopez.banking.transfers.infrastructure;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

/**
 * 20 transferencias simultáneas de 100 desde una cuenta con 1000:
 * exactamente 10 deben pasar y el saldo debe terminar en cero, nunca negativo.
 */
@QuarkusTest
class ConcurrentTransfersTest {

    @Inject
    TestData data;

    @Test
    @TestSecurity(user = "alice", roles = "customer")
    void parallel_transfers_never_overdraw_the_account() throws Exception {
        String from = data.account("alice", "1000");
        String to = data.account("bob", "0");
        String body = """
                {"sourceAccountId":"%s","targetAccountId":"%s","amount":100,"currency":"PEN"}""".formatted(from, to);

        List<Callable<Integer>> calls = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            calls.add(() -> given().contentType(ContentType.JSON)
                    .header("Idempotency-Key", UUID.randomUUID().toString())
                    .body(body)
                    .when().post("/transfers")
                    .then().extract().statusCode());
        }

        ExecutorService pool = Executors.newFixedThreadPool(10);
        int created = 0;
        int rejected = 0;
        try {
            for (Future<Integer> result : pool.invokeAll(calls)) {
                int status = result.get();
                if (status == 201) {
                    created++;
                } else if (status == 422) {
                    rejected++;
                }
            }
        } finally {
            pool.shutdown();
        }

        assertEquals(10, created);
        assertEquals(10, rejected);
        float balance = given().when().get("/accounts/{id}/balance", from).then().extract().path("balance");
        assertEquals(0.0f, balance);
    }
}
