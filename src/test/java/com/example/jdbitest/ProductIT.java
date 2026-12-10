package com.example.jdbitest;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
class ProductIT {

    private static final String KEYBOARD = """
            {"name": "Keyboard", "price": 49.95}""";

    @Autowired
    private RestTestClient client;

    @Autowired
    private JdbcClient jdbcClient;

    @BeforeEach
    void emptyTable() {
        jdbcClient.sql("TRUNCATE product CASCADE").update();
    }

    @Test
    void shouldCreateProductAndReadItBack() {
        URI location = create(KEYBOARD);

        client.get().uri(location).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isNumber()
                .jsonPath("$.name").isEqualTo("Keyboard")
                .jsonPath("$.price").isEqualTo(49.95);
    }

    @Test
    void shouldListProductsInIdOrder() {
        create(KEYBOARD);
        create("""
                {"name": "Desk", "price": 0}""");

        client.get().uri("/products").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[0].name").isEqualTo("Keyboard")
                .jsonPath("$[1].name").isEqualTo("Desk");
    }

    @Test
    void shouldUpdateProduct() {
        URI location = create(KEYBOARD);

        client.put().uri(location)
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"name": "Mouse", "price": 19.50}""")
                .exchange()
                .expectStatus().isOk();

        client.get().uri(location).exchange()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Mouse")
                .jsonPath("$.price").isEqualTo(19.5);
    }

    @Test
    void shouldDeleteProduct() {
        URI location = create(KEYBOARD);

        client.delete().uri(location).exchange().expectStatus().isNoContent();

        client.get().uri(location).exchange().expectStatus().isNotFound();
    }

    @Test
    void shouldReturnNotFound_whenReadingMissingProduct() {
        client.get().uri("/products/999999").exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.detail").isEqualTo("Product 999999 not found");
    }

    @Test
    void shouldReturnNotFound_whenListingOrdersOfMissingProduct() {
        client.get().uri("/products/999999/orders").exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.detail").isEqualTo("Product 999999 not found");
    }

    @Test
    void shouldReturnNotFound_whenUpdatingMissingProduct() {
        client.put().uri("/products/999999")
                .contentType(MediaType.APPLICATION_JSON)
                .body(KEYBOARD)
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void shouldReturnNotFound_whenDeletingMissingProduct() {
        client.delete().uri("/products/999999").exchange().expectStatus().isNotFound();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{\"price\": 1}",
        "{\"name\": \" \", \"price\": 1}",
        "{\"name\": \"N\"}",
        "{\"name\": \"N\", \"price\": -0.01}",
        "{\"name\": \"N\", \"price\": 1.001}",
        "{\"name\": \"N\", \"price\": 100000000}",
        "{\"name\": \"N\", \"price\": \"cheap\"}",
    })
    void shouldRejectInvalidProduct(String body) {
        client.post().uri("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void shouldReturnConflict_whenCreatingWithTakenName() {
        create(KEYBOARD);

        client.post().uri("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"name": "KEYBOARD", "price": 1}""")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void shouldReturnConflict_whenUpdatingToTakenName() {
        create(KEYBOARD);
        URI desk = create("""
                {"name": "Desk", "price": 120}""");

        client.put().uri(desk)
                .contentType(MediaType.APPLICATION_JSON)
                .body(KEYBOARD)
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void shouldRejectProduct_whenNameExceedsMaxLength() {
        client.post().uri("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"name": "%s", "price": 1}""".formatted("n".repeat(101)))
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void shouldTrimName_whenCreatingAndUpdating() {
        URI location = create("""
                {"name": "  Desk ", "price": 1}""");

        client.get().uri(location).exchange()
                .expectBody().jsonPath("$.name").isEqualTo("Desk");

        client.put().uri(location)
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"name": " Lamp  ", "price": 1}""")
                .exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.name").isEqualTo("Lamp");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "ote          | Notebook",
        "NOTE         | Notebook",
        "pen foun     | Fountain pen",
        "'  desk   LAMP '| Desk lamp",
    })
    void shouldFindProducts_whenNameContainsAllWords_ignoringCaseAndOrder(String query, String expected) {
        createNamed("Notebook");
        createNamed("Fountain pen");
        createNamed("Desk lamp");

        client.get().uri("/products?name={name}", query).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(1)
                .jsonPath("$[0].name").isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"pen lamp", "xyz"})
    void shouldFindNoProducts_whenSomeWordIsMissing(String query) {
        createNamed("Fountain pen");
        createNamed("Desk lamp");

        client.get().uri("/products?name={name}", query).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(0);
    }

    @ParameterizedTest
    @CsvSource({"%,100% cotton", "_,snake_case", "\\,back\\slash"})
    void shouldMatchLikeWildcardsLiterally(String query, String expected) {
        createNamed("100% cotton");
        createNamed("snake_case");
        createNamed("back\\\\slash");
        createNamed("plain");

        client.get().uri("/products?name={name}", query).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(1)
                .jsonPath("$[0].name").isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void shouldListAllProductsInIdOrder_whenQueryIsBlank(String query) {
        createNamed("Notebook");
        createNamed("Desk lamp");

        client.get().uri("/products?name={name}", query).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[0].name").isEqualTo("Notebook")
                .jsonPath("$[1].name").isEqualTo("Desk lamp");
    }

    private void createNamed(String jsonEscapedName) {
        create("""
                {"name": "%s", "price": 1}""".formatted(jsonEscapedName));
    }

    private URI create(String body) {
        URI location = client.post().uri("/products")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange()
                .expectStatus().isCreated()
                .returnResult(Void.class)
                .getResponseHeaders()
                .getLocation();
        assertThat(location).isNotNull();
        return location;
    }
}
