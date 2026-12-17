package com.frontline.tickets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

// Requests for event 2, which starts with one ticket type (id 3)
final class TestRequests {

    static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    // Earlier than the time in FixedClockConfig
    static final String BEFORE_NOW = "2026-11-30T09:00:00";
    static final String CLAIM_BODY = """
            {"ticketTypeId":3,"buyerName":"Ama Mensah","buyerEmail":"ama@example.com"}
            """;

    private TestRequests() {}

    static void sellOutEvent2(MockMvc mockMvc) throws Exception {
        int places = placesForEvent2(mockMvc);
        for (int i = 1; i <= places; i++) {
            mockMvc.perform(claimForEvent2("key-" + i)).andExpect(status().isCreated());
        }
    }

    static MockHttpServletRequestBuilder claimForEvent2(String key) {
        return post("/api/events/2/claims")
                .header(IDEMPOTENCY_KEY_HEADER, key)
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

    private static int placesForEvent2(MockMvc mockMvc) throws Exception {
        String ticketType = mockMvc.perform(get("/api/events/2/ticket-types/3"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(ticketType, "$.capacity");
    }
}
