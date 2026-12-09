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
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(TestcontainersConfiguration.class)
class CustomerIT {

    @Autowired
    private RestTestClient client;

    @Autowired
    private JdbcClient jdbcClient;

    @BeforeEach
    void emptyTable() {
        jdbcClient.sql("TRUNCATE customer CASCADE").update();
    }

    @Test
    void shouldCreateCustomerAndReadItBack() {
        URI location = create("Ada Lovelace", "ada@example.com");

        client.get().uri(location).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isNumber()
                .jsonPath("$.name").isEqualTo("Ada Lovelace")
                .jsonPath("$.email").isEqualTo("ada@example.com");
    }

    @Test
    void shouldListCustomersInIdOrder() {
        create("Ada Lovelace", "ada@example.com");
        create("Alan Turing", "alan@example.com");

        client.get().uri("/customers").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[0].name").isEqualTo("Ada Lovelace")
                .jsonPath("$[1].name").isEqualTo("Alan Turing");
    }

    @ParameterizedTest
    @CsvSource({"Ada Lovelace,4", "lovelace ada,4"})
    void shouldListCustomersContainingAnyWholeWord_ignoringCase(String query, int expected) {
        create("Ada Lovelace", "ada1@example.com");
        create("ada lovelace", "ada2@example.com");
        create("Lovelace", "ada3@example.com");
        create("Ada", "ada4@example.com");
        create("Alan Turing", "alan@example.com");

        client.get().uri("/customers?name={name}", query).exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.length()").isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Ad", "lace", " "})
    void shouldNotListCustomers_whenNoWholeWordMatches(String query) {
        create("Ada Lovelace", "ada1@example.com");

        client.get().uri("/customers?name={name}", query).exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.length()").isEqualTo(0);
    }

    @Test
    void shouldUpdateCustomer() {
        URI location = create("Ada Lovelace", "ada@example.com");

        update(location, "Ada King", "countess@example.com").expectStatus().isOk();

        client.get().uri(location).exchange()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Ada King")
                .jsonPath("$.email").isEqualTo("countess@example.com");
    }

    @Test
    void shouldDeleteCustomer() {
        URI location = create("Ada Lovelace", "ada@example.com");

        client.delete().uri(location).exchange().expectStatus().isNoContent();

        client.get().uri(location).exchange().expectStatus().isNotFound();
    }

    @ParameterizedTest
    @ValueSource(strings = {"GET", "PUT", "DELETE"})
    void shouldReturnNotFound_whenCustomerDoesNotExist(String method) {
        var request = client.method(HttpMethod.valueOf(method)).uri("/customers/999999");
        var response = method.equals("PUT")
                ? request.contentType(MediaType.APPLICATION_JSON)
                        .body(body("Nobody", "nobody@example.com")).exchange()
                : request.exchange();

        response.expectStatus().isNotFound()
                .expectBody().jsonPath("$.detail").isEqualTo("Customer 999999 not found");
    }

    @Test
    void shouldReturnNotFound_whenListingOrdersOfMissingCustomer() {
        client.get().uri("/customers/999999/orders").exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.detail").isEqualTo("Customer 999999 not found");
    }

    @ParameterizedTest
    @CsvSource({
        "'', ada@example.com",
        "Ada, ''",
        "Ada, not-an-email",
    })
    void shouldRejectInvalidCustomer(String name, String email) {
        client.post().uri("/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body(name, email))
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void shouldReturnConflict_whenCreatingWithTakenEmail() {
        create("Ada Lovelace", "ada@example.com");

        client.post().uri("/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body("Impostor", "ADA@example.com"))
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void shouldReturnConflict_whenUpdatingToTakenEmail() {
        create("Ada Lovelace", "ada@example.com");
        URI alan = create("Alan Turing", "alan@example.com");

        update(alan, "Alan Turing", "ada@example.com").expectStatus().isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void shouldTrimNameAndEmail_whenCreatingAndUpdating() {
        URI location = create("  Ada Lovelace ", " ada@example.com  ");

        client.get().uri(location).exchange()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Ada Lovelace")
                .jsonPath("$.email").isEqualTo("ada@example.com");

        update(location, " Ada King  ", "  countess@example.com ")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Ada King")
                .jsonPath("$.email").isEqualTo("countess@example.com");
    }

    private RestTestClient.ResponseSpec update(URI location, String name, String email) {
        return client.put().uri(location)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body(name, email))
                .exchange();
    }

    private URI create(String name, String email) {
        URI location = client.post().uri("/customers")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body(name, email))
                .exchange()
                .expectStatus().isCreated()
                .returnResult(Void.class)
                .getResponseHeaders()
                .getLocation();
        assertThat(location).isNotNull();
        return location;
    }

    private static String body(String name, String email) {
        return """
                {"name": "%s", "email": "%s"}""".formatted(name, email);
    }
}
