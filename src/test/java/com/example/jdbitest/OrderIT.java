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
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.client.RestTestClient;
import tools.jackson.databind.node.ObjectNode;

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

        changePrice(keyboard, "Keyboard", "59.95");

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

        client.get().uri("/orders").exchange()
                .expectBody().jsonPath("$.length()").isEqualTo(0);
    }

    @Test
    void shouldReturnNotFound_whenOrderDoesNotExist() {
        client.get().uri("/orders/999999").exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.detail").isEqualTo("Order 999999 not found");
    }

    @Test
    void shouldListOrdersWithTheirLines() {
        place(order(ada, line(keyboard, 2), line(desk, 1))).expectStatus().isCreated();
        place(order(ada, line(desk, 3))).expectStatus().isCreated();

        client.get().uri("/orders").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[0].customer.name").isEqualTo("Ada Lovelace")
                .jsonPath("$[0].lines.length()").isEqualTo(2)
                .jsonPath("$[1].lines.length()").isEqualTo(1)
                .jsonPath("$[1].lines[0].product.name").isEqualTo("Desk")
                .jsonPath("$[1].lines[0].quantity").isEqualTo(3);
    }

    @Test
    void shouldReplaceLines_keepingOriginalPriceForProductsAlreadyOrdered() {
        long mouse = createdId("/products", """
                {"name": "Mouse", "price": 10.00}""");
        URI location = createdLocation(place(order(ada, line(keyboard, 1), line(desk, 1))));
        changePrice(keyboard, "Keyboard", "59.95");
        changePrice(mouse, "Mouse", "12.50");

        replaceLines(location, line(keyboard, 4), line(mouse, 2)).expectStatus().isOk();

        client.get().uri(location).exchange()
                .expectBody()
                .jsonPath("$.lines.length()").isEqualTo(2)
                .jsonPath("$.lines[0].product.name").isEqualTo("Keyboard")
                .jsonPath("$.lines[0].quantity").isEqualTo(4)
                .jsonPath("$.lines[0].unitPrice").isEqualTo(49.95)
                .jsonPath("$.lines[1].product.name").isEqualTo("Mouse")
                .jsonPath("$.lines[1].unitPrice").isEqualTo(12.5);
    }

    @Test
    void shouldKeepCustomer_whenUpdateNamesAnotherOne() {
        long alan = createdId("/customers", """
                {"name": "Alan Turing", "email": "alan@example.com"}""");
        URI location = createdLocation(place(order(ada, line(keyboard, 1))));

        put(location, order(alan, line(desk, 1)))
                .expectStatus().isOk()
                .expectBody().jsonPath("$.customer.name").isEqualTo("Ada Lovelace");
    }

    @Test
    void shouldLeaveOrderUnchanged_whenUpdateNamesUnknownProduct() {
        URI location = createdLocation(place(order(ada, line(keyboard, 1))));

        replaceLines(location, line(desk, 1), line(999999, 1))
                .expectStatus().isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);

        client.get().uri(location).exchange()
                .expectBody()
                .jsonPath("$.lines.length()").isEqualTo(1)
                .jsonPath("$.lines[0].product.name").isEqualTo("Keyboard");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{}",
        "{\"lines\": []}",
        "{\"lines\": [{\"productId\": 1, \"quantity\": 0}]}",
        "{\"lines\": [{\"productId\": 1, \"quantity\": 1}, {\"productId\": 1, \"quantity\": 2}]}",
    })
    void shouldRejectInvalidUpdate(String body) {
        URI location = createdLocation(place(order(ada, line(keyboard, 1))));

        put(location, body).expectStatus().isBadRequest();
    }

    @Test
    void shouldReturnNotFound_whenUpdatingMissingOrder() {
        replaceLines(URI.create("/orders/999999"), line(keyboard, 1)).expectStatus().isNotFound();
    }

    @Test
    void shouldDeleteOrderAndItsLines() {
        URI location = createdLocation(place(order(ada, line(keyboard, 1))));

        client.delete().uri(location).exchange().expectStatus().isNoContent();

        client.get().uri(location).exchange().expectStatus().isNotFound();
        // The product is free again only if the order's lines are gone.
        client.delete().uri("/products/" + keyboard).exchange().expectStatus().isNoContent();
    }

    @Test
    void shouldReturnNotFound_whenDeletingMissingOrder() {
        client.delete().uri("/orders/999999").exchange().expectStatus().isNotFound();
    }

    @Test
    void shouldReturnConflict_whenDeletingCustomerWithOrders() {
        place(order(ada, line(keyboard, 1))).expectStatus().isCreated();

        client.delete().uri("/customers/" + ada).exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectBody().jsonPath("$.detail").isEqualTo("Customer " + ada + " has orders");
    }

    @Test
    void shouldReturnConflict_whenDeletingOrderedProduct() {
        place(order(ada, line(keyboard, 1))).expectStatus().isCreated();

        client.delete().uri("/products/" + keyboard).exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectBody().jsonPath("$.detail").isEqualTo("Product " + keyboard + " is on an order");
    }

    @Test
    void shouldListOnlyThatCustomersOrdersWithTheirLines() {
        SampleOrders orders = placeSampleOrders();
        String expected = "[%s,%s]".formatted(fetchOrder(orders.adasFirst()), fetchOrder(orders.adasSecond()));

        client.get().uri("/customers/{id}/orders", ada).exchange()
                .expectStatus().isOk()
                .expectBody()
                .json(expected, JsonCompareMode.STRICT);
    }

    @Test
    void shouldListNothing_whenCustomerHasNoOrders() {
        SampleOrders orders = placeSampleOrders();

        client.get().uri("/customers/{id}/orders", orders.grace()).exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(0);
    }

    @Test
    void shouldListOrdersContainingTheProductWithWhoPlacedThem() {
        SampleOrders orders = placeSampleOrders();
        String expected = "[%s,%s]".formatted(
                fetchOrder(orders.adasFirst()).without("lines"), fetchOrder(orders.alans()).without("lines"));

        client.get().uri("/products/{id}/orders", keyboard).exchange()
                .expectStatus().isOk()
                .expectBody().json(expected, JsonCompareMode.STRICT);
    }

    @Test
    void shouldListNothing_whenProductWasNeverOrdered() {
        SampleOrders orders = placeSampleOrders();

        client.get().uri("/products/{id}/orders", orders.lamp()).exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(0);
    }

    @Test
    void shouldTotalWhatEachCustomerSpent_includingThoseWithNoOrders() {
        SampleOrders orders = placeSampleOrders();

        // Ada: 120.00 * 1 + 49.95 * 2 + 120.00 * 4 at the prices ordered, not the later 59.95.
        // Alan: 49.95 * 3. Grace has ordered nothing.
        client.get().uri("/customers/spending").exchange()
                .expectStatus().isOk()
                .expectBody().json("""
                        [{"customer": {"id": %d}, "totalSpent": 699.90},
                         {"customer": {"id": %d}, "totalSpent": 149.85},
                         {"customer": {"id": %d}, "totalSpent": 0}]"""
                        .formatted(ada, orders.alan(), orders.grace()), JsonCompareMode.LENIENT);
    }

    @Test
    void shouldListOnlyProductsNeverOrdered() {
        SampleOrders orders = placeSampleOrders();

        client.get().uri("/products/unordered").exchange()
                .expectStatus().isOk()
                .expectBody().json("""
                        [{"id": %d, "name": "Lamp", "price": 15.00}]""".formatted(orders.lamp()),
                        JsonCompareMode.STRICT);
    }

    private record SampleOrders(long alan, long grace, long lamp, long adasFirst, long adasSecond, long alans) {
    }

    // Two customers with orders, one without, and a product never ordered.
    private SampleOrders placeSampleOrders() {
        long alan = createdId("/customers", """
                {"name": "Alan Turing", "email": "alan@example.com"}""");
        long grace = createdId("/customers", """
                {"name": "Grace Hopper", "email": "grace@example.com"}""");
        long lamp = createdId("/products", """
                {"name": "Lamp", "price": 15.00}""");
        long adasFirst = createdId("/orders", order(ada, line(desk, 1), line(keyboard, 2)));
        long adasSecond = createdId("/orders", order(ada, line(desk, 4)));
        long alans = createdId("/orders", order(alan, line(keyboard, 3)));

        // A later price change tells the ordered price apart from the current one.
        changePrice(keyboard, "Keyboard", "59.95");

        // Makes date order and storage order differ from id order, which the results must follow.
        jdbcClient.sql("UPDATE orders SET placed_at = placed_at + INTERVAL '1 day' WHERE id = ?")
                .param(adasFirst)
                .update();
        return new SampleOrders(alan, grace, lamp, adasFirst, adasSecond, alans);
    }

    private ObjectNode fetchOrder(long id) {
        return client.get().uri("/orders/{id}", id).exchange()
                .expectStatus().isOk()
                .returnResult(ObjectNode.class)
                .getResponseBody();
    }

    private void changePrice(long productId, String name, String price) {
        put(URI.create("/products/" + productId), """
                {"name": "%s", "price": %s}""".formatted(name, price))
                .expectStatus().isOk();
    }

    private RestTestClient.ResponseSpec replaceLines(URI order, String... lines) {
        return put(order, """
                {"lines": [%s]}""".formatted(String.join(",", lines)));
    }

    private RestTestClient.ResponseSpec put(URI uri, String body) {
        return client.put().uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange();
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
