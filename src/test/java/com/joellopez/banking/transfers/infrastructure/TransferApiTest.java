package com.joellopez.banking.transfers.infrastructure;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class TransferApiTest {

    @Inject
    TestData data;

    String aliceAccount;
    String bobAccount;

    @BeforeEach
    void setUp() {
        aliceAccount = data.account("alice", "1000.00");
        bobAccount = data.account("bob", "0");
    }

    private static String transfer(String from, String to, String amount) {
        return """
                {"sourceAccountId":"%s","targetAccountId":"%s","amount":%s,"currency":"PEN","description":"Prueba"}"""
                .formatted(from, to, amount);
    }

    @Test
    void rejects_anonymous_requests() {
        given().contentType(ContentType.JSON).header("Idempotency-Key", UUID.randomUUID().toString())
                .body(transfer(aliceAccount, bobAccount, "10"))
                .when().post("/transfers")
                .then().statusCode(401);
    }

    @Test
    @TestSecurity(user = "alice", roles = "customer")
    void customer_transfers_and_balances_change() {
        given().contentType(ContentType.JSON).header("Idempotency-Key", UUID.randomUUID().toString())
                .body(transfer(aliceAccount, bobAccount, "150.25"))
                .when().post("/transfers")
                .then().statusCode(201)
                .body("transferId", notNullValue())
                .body("amount", equalTo(150.25f));

        given().when().get("/accounts/{id}/balance", aliceAccount)
                .then().statusCode(200).body("balance", equalTo(849.75f));

        given().when().get("/accounts/{id}/statement", aliceAccount)
                .then().statusCode(200)
                .body("$", hasSize(1))
                .body("[0].direction", equalTo("DEBIT"));
    }

    @Test
    @TestSecurity(user = "alice", roles = "customer")
    void retry_with_same_idempotency_key_does_not_charge_twice() {
        String key = UUID.randomUUID().toString();
        String firstId = given().contentType(ContentType.JSON).header("Idempotency-Key", key)
                .body(transfer(aliceAccount, bobAccount, "100"))
                .when().post("/transfers")
                .then().statusCode(201).extract().path("transferId");

        given().contentType(ContentType.JSON).header("Idempotency-Key", key)
                .body(transfer(aliceAccount, bobAccount, "100"))
                .when().post("/transfers")
                .then().statusCode(200)
                .header("Idempotent-Replayed", "true")
                .body("transferId", equalTo(firstId));

        given().contentType(ContentType.JSON).header("Idempotency-Key", key)
                .body(transfer(aliceAccount, bobAccount, "999"))
                .when().post("/transfers")
                .then().statusCode(409).body("code", equalTo("IDEMPOTENCY_CONFLICT"));

        given().when().get("/accounts/{id}/balance", aliceAccount)
                .then().body("balance", equalTo(900.0f));
    }

    @Test
    @TestSecurity(user = "alice", roles = "customer")
    void business_rules_are_reported_as_problem_details() {
        given().contentType(ContentType.JSON).header("Idempotency-Key", UUID.randomUUID().toString())
                .body(transfer(aliceAccount, bobAccount, "1000.01"))
                .when().post("/transfers")
                .then().statusCode(422)
                .contentType("application/problem+json")
                .body("code", equalTo("INSUFFICIENT_FUNDS"));

        given().contentType(ContentType.JSON).header("Idempotency-Key", UUID.randomUUID().toString())
                .body(transfer(aliceAccount, bobAccount, "-5"))
                .when().post("/transfers")
                .then().statusCode(400);

        given().contentType(ContentType.JSON)
                .body(transfer(aliceAccount, bobAccount, "5"))
                .when().post("/transfers")
                .then().statusCode(400);
    }

    @Test
    @TestSecurity(user = "bob", roles = "customer")
    void customer_cannot_touch_someone_elses_account() {
        given().contentType(ContentType.JSON).header("Idempotency-Key", UUID.randomUUID().toString())
                .body(transfer(aliceAccount, bobAccount, "10"))
                .when().post("/transfers")
                .then().statusCode(403).body("code", equalTo("ACCESS_DENIED"));

        given().when().get("/accounts/{id}/balance", aliceAccount)
                .then().statusCode(403);
    }

    @Test
    @TestSecurity(user = "olivia", roles = "operator")
    void operator_can_read_any_account_but_cannot_move_money() {
        given().when().get("/accounts/{id}/balance", aliceAccount)
                .then().statusCode(200).body("ownerId", equalTo("alice"));

        given().contentType(ContentType.JSON).header("Idempotency-Key", UUID.randomUUID().toString())
                .body(transfer(aliceAccount, bobAccount, "10"))
                .when().post("/transfers")
                .then().statusCode(403);
    }

    @Test
    @TestSecurity(user = "carla", roles = "customer")
    void customer_opens_account_and_lists_it() {
        given().contentType(ContentType.JSON).body("{\"currency\":\"USD\"}")
                .when().post("/accounts")
                .then().statusCode(201).body("accountId", notNullValue());

        given().when().get("/accounts")
                .then().statusCode(200).body("$", hasSize(1)).body("[0].currency", equalTo("USD"));
    }
}
