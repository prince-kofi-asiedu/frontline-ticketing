package com.frontline.tickets;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(
        useMainMethod = SpringBootTest.UseMainMethod.ALWAYS,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TicketsApiApplicationTest {

    @LocalServerPort
    private int port;

    @Test
    void theStartedServerListsTheSeededEvents() {
        given().port(port)
                .when().get("/api/events")
                .then().statusCode(200)
                .body("name", contains("Highlife Night", "Tech in Kumasi"));
    }
}
