package com.example.jdbitest;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.client.RestTestClient;
import tools.jackson.databind.node.ObjectNode;

/** Fails until the join exercises are solved, so the normal build leaves the "exercise" tag out. */
@Tag("exercise")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(TestcontainersConfiguration.class)
class ExerciseIT {

    @Autowired
    private RestTestClient client;

    @Autowired
    private JdbcClient jdbcClient;

    private long ada;
    private long alan;
    private long grace;
    private long keyboard;
    private long desk;
    private long lamp;
    private long adasFirst;
    private long alans;
    private long adasSecond;

    @BeforeEach
    void placeOrders() {
        jdbcClient.sql("TRUNCATE customer, product CASCADE").update();
        ada = createdId("/customers", """
                {"name": "Ada Lovelace", "email": "ada@example.com"}""");
        alan = createdId("/customers", """
                {"name": "Alan Turing", "email": "alan@example.com"}""");
        grace = createdId("/customers", """
                {"name": "Grace Hopper", "email": "grace@example.com"}""");
        keyboard = createdId("/products", """
                {"name": "Keyboard", "price": 49.95}""");
        desk = createdId("/products", """
                {"name": "Desk", "price": 120.00}""");
        lamp = createdId("/products", """
                {"name": "Lamp", "price": 15.00}""");
        adasFirst = createdId("/orders", """
                {"customerId": %d, "lines": [{"productId": %d, "quantity": 1}, {"productId": %d, "quantity": 2}]}"""
                .formatted(ada, desk, keyboard));
        alans = createdId("/orders", """
                {"customerId": %d, "lines": [{"productId": %d, "quantity": 3}]}""".formatted(alan, keyboard));
        adasSecond = createdId("/orders", """
                {"customerId": %d, "lines": [{"productId": %d, "quantity": 4}]}""".formatted(ada, desk));
        // A later price change tells the ordered price apart from the current one.
        client.put().uri("/products/" + keyboard)
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"name": "Keyboard", "price": 59.95}""")
                .exchange()
                .expectStatus().isOk();
        // Makes date order and storage order differ from id order, which the results must follow.
        jdbcClient.sql("UPDATE orders SET placed_at = placed_at + INTERVAL '1 day' WHERE id = ?")
                .param(adasFirst)
                .update();
    }

    @Test
    void exercise1_shouldListOnlyThatCustomersOrdersWithTheirLines() {
        // GET /orders/{id} is already solved, so it says what each order must look like.
        String expected = "[%s,%s]".formatted(order(adasFirst), order(adasSecond));

        client.get().uri("/customers/{id}/orders", ada).exchange()
                .expectStatus().isOk()
                .expectBody().json(expected, JsonCompareMode.STRICT);
    }

    @Test
    void exercise1_shouldListNothing_whenCustomerHasNoOrders() {
        client.get().uri("/customers/{id}/orders", grace).exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(0);
    }

    @Test
    void exercise2_shouldListOrdersContainingTheProductWithWhoPlacedThem() {
        String expected = "[%s,%s]".formatted(
                order(adasFirst).without("lines"), order(alans).without("lines"));

        client.get().uri("/products/{id}/orders", keyboard).exchange()
                .expectStatus().isOk()
                .expectBody().json(expected, JsonCompareMode.STRICT);
    }

    @Test
    void exercise2_shouldListNothing_whenProductWasNeverOrdered() {
        client.get().uri("/products/{id}/orders", lamp).exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(0);
    }

    @Test
    void exercise3_shouldTotalWhatEachCustomerSpent_includingThoseWithNoOrders() {
        // Ada: 120.00 * 1 + 49.95 * 2 + 120.00 * 4 at the prices ordered, not the later 59.95.
        // Alan: 49.95 * 3. Grace has ordered nothing.
        client.get().uri("/customers/spending").exchange()
                .expectStatus().isOk()
                .expectBody().json("""
                        [{"customer": {"id": %d}, "totalSpent": 699.90},
                         {"customer": {"id": %d}, "totalSpent": 149.85},
                         {"customer": {"id": %d}, "totalSpent": 0}]"""
                        .formatted(ada, alan, grace), JsonCompareMode.LENIENT);
    }

    @Test
    void exercise4_shouldListOnlyProductsNeverOrdered() {
        client.get().uri("/products/unordered").exchange()
                .expectStatus().isOk()
                .expectBody().json("""
                        [{"id": %d, "name": "Lamp", "price": 15.00}]""".formatted(lamp), JsonCompareMode.STRICT);
    }

    private ObjectNode order(long id) {
        return client.get().uri("/orders/{id}", id).exchange()
                .expectStatus().isOk()
                .returnResult(ObjectNode.class)
                .getResponseBody();
    }

    private long createdId(String path, String body) {
        URI location = client.post().uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange()
                .expectStatus().isCreated()
                .returnResult(Void.class)
                .getResponseHeaders()
                .getLocation();
        assertThat(location).isNotNull();
        return Long.parseLong(location.getPath().substring(path.length() + 1));
    }
}
