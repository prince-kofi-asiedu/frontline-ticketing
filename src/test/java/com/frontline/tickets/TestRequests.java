package com.frontline.tickets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

// Requests for event 2, which starts with one ticket type (id 3)
final class TestRequests {

    static final int EVENT_2_PLACES = 5;
    static final String CLAIM_BODY = """
            {"ticketTypeId":3,"buyerName":"Ama Mensah","buyerEmail":"ama@example.com"}
            """;

    private TestRequests() {}

    static MockHttpServletRequestBuilder claimForEvent2(String key) {
        return post("/api/events/2/claims")
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content(CLAIM_BODY);
    }

    static MockHttpServletRequestBuilder moveEvent2To(String startsAt) {
        return put("/api/events/2")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name":"Tech in Kumasi","venue":"Kumasi City Hall","startsAt":"%s"}
                        """.formatted(startsAt));
    }
}
