package com.example.jdbitest;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(TestcontainersConfiguration.class)
class OrderIT {

    @Autowired
    private RestTestClient client;

    @Autowired
    private JdbcClient jdbcClient;

    private long ada;
    private long keyboard;
    private long desk;

    @BeforeEach
    void createCustomerAndProducts() {
        jdbcClient.sql("TRUNCATE customer, product CASCADE").update();
        ada = createdId("/customers", """
                {"name": "Ada Lovelace", "email": "ada@example.com"}""");
        keyboard = createdId("/products", """
                {"name": "Keyboard", "price": 49.95}""");
        desk = createdId("/products", """
                {"name": "Desk", "price": 120.00}""");
    }

    @Test
    void shouldPlaceOrderAndViewItWithCustomerLinesAndProducts() {
        URI location = createdLocation(place(order(ada, line(keyboard, 2), line(desk, 1))));

        client.get().uri(location).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isNumber()
                .jsonPath("$.placedAt").isNotEmpty()
                .jsonPath("$.customer.name").isEqualTo("Ada Lovelace")
                .jsonPath("$.lines.length()").isEqualTo(2)
                .jsonPath("$.lines[0].product.name").isEqualTo("Keyboard")
                .jsonPath("$.lines[0].quantity").isEqualTo(2)
                .jsonPath("$.lines[0].unitPrice").isEqualTo(49.95)
                .jsonPath("$.lines[1].product.name").isEqualTo("Desk")
                .jsonPath("$.lines[1].quantity").isEqualTo(1);
    }

    @Test
    void shouldKeepOrderedPrice_whenProductPriceChanges() {
        URI location = createdLocation(place(order(ada, line(keyboard, 1))));

        client.put().uri("/products/" + keyboard)
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"name": "Keyboard", "price": 59.95}""")
                .exchange()
                .expectStatus().isOk();

        client.get().uri(location).exchange()
                .expectBody()
                .jsonPath("$.lines[0].unitPrice").isEqualTo(49.95)
                .jsonPath("$.lines[0].product.price").isEqualTo(59.95);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{\"lines\": [{\"productId\": 1, \"quantity\": 1}]}",
        "{\"customerId\": 1}",
        "{\"customerId\": 1, \"lines\": []}",
        "{\"customerId\": 1, \"lines\": [null]}",
        "{\"customerId\": 1, \"lines\": [{\"quantity\": 1}]}",
        "{\"customerId\": 1, \"lines\": [{\"productId\": 1}]}",
        "{\"customerId\": 1, \"lines\": [{\"productId\": 1, \"quantity\": 0}]}",
        "{\"customerId\": 1, \"lines\": [{\"productId\": 1, \"quantity\": 1}, {\"productId\": 1, \"quantity\": 2}]}",
    })
    void shouldRejectInvalidOrder(String body) {
        place(body).expectStatus().isBadRequest();
    }

    @Test
    void shouldReturnUnprocessable_whenCustomerIsUnknown() {
        place(order(999999, line(keyboard, 1)))
                .expectStatus().isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT)
                .expectBody().jsonPath("$.detail").isEqualTo("Customer 999999 does not exist");
    }

    @Test
    void shouldSaveNothing_whenAProductIsUnknown() {
        place(order(ada, line(keyboard, 1), line(999999, 1)))
                .expectStatus().isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT)
                .expectBody().jsonPath("$.detail").isEqualTo("Product 999999 does not exist");

        // Orders cannot be listed through the API, so the rollback is only visible in the table.
        assertThat(jdbcClient.sql("SELECT count(*) FROM orders").query(Long.class).single()).isZero();
    }

    @Test
    void shouldReturnNotFound_whenOrderDoesNotExist() {
        client.get().uri("/orders/999999").exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.detail").isEqualTo("Order 999999 not found");
    }

    private static String order(long customerId, String... lines) {
        return """
                {"customerId": %d, "lines": [%s]}""".formatted(customerId, String.join(",", lines));
    }

    private static String line(long productId, int quantity) {
        return """
                {"productId": %d, "quantity": %d}""".formatted(productId, quantity);
    }

    private RestTestClient.ResponseSpec place(String body) {
        return post("/orders", body);
    }

    private RestTestClient.ResponseSpec post(String path, String body) {
        return client.post().uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange();
    }

    private long createdId(String path, String body) {
        URI location = createdLocation(post(path, body));
        return Long.parseLong(location.getPath().substring(path.length() + 1));
    }

    private static URI createdLocation(RestTestClient.ResponseSpec response) {
        URI location = response.expectStatus().isCreated()
                .returnResult(Void.class)
                .getResponseHeaders()
                .getLocation();
        assertThat(location).isNotNull();
        return location;
    }
}
