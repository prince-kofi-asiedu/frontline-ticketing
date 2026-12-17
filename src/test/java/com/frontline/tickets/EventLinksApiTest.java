package com.frontline.tickets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.hateoas.MediaTypes;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

// The links in event responses. Event 2 has one ticket type (id 3) with 5 places.
@SpringBootTest
@Import(FixedClockConfig.class)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class EventLinksApiTest {

    private static final String EVENTS = "http://localhost/api/events";
    private static final String BODY =
            "{\"name\":\"Afrobeats Live\",\"venue\":\"Cape Coast Castle grounds\","
                    + "\"startsAt\":\"2027-03-06T18:00:00\"}";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void anEventWithTicketsLinksToClaiming() throws Exception {
        mockMvc.perform(get("/api/events/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Tech in Kumasi"))
                .andExpect(jsonPath("$._links.length()").value(4))
                .andExpect(jsonPath("$._links.self.href").value(EVENTS + "/2"))
                .andExpect(jsonPath("$._links.events.href").value(EVENTS))
                .andExpect(jsonPath("$._links.ticket-types.href").value(EVENTS + "/2/ticket-types"))
                .andExpect(jsonPath("$._links.claim-ticket.href").value(EVENTS + "/2/claims"));
    }

    @Test
    void aSoldOutEventDoesNotOfferClaiming() throws Exception {
        for (int i = 1; i <= TestRequests.EVENT_2_PLACES; i++) {
            mockMvc.perform(TestRequests.claimForEvent2("key-" + i))
                    .andExpect(status().isCreated());
        }

        mockMvc.perform(get("/api/events/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.length()").value(3))
                .andExpect(jsonPath("$._links.ticket-types.href").value(EVENTS + "/2/ticket-types"))
                .andExpect(jsonPath("$._links.claim-ticket").doesNotExist());
    }

    @Test
    void aStartedEventDoesNotOfferClaiming() throws Exception {
        moveEvent2To("2026-11-30T09:00:00");

        mockMvc.perform(get("/api/events/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.length()").value(3))
                .andExpect(jsonPath("$._links.claim-ticket").doesNotExist());
    }

    @Test
    void aNewEventLinksToTicketTypesButNotToClaiming() throws Exception {
        mockMvc.perform(post("/api/events").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", EVENTS + "/3"))
                .andExpect(jsonPath("$._links.length()").value(3))
                .andExpect(jsonPath("$._links.self.href").value(EVENTS + "/3"))
                .andExpect(jsonPath("$._links.events.href").value(EVENTS))
                .andExpect(jsonPath("$._links.ticket-types.href")
                        .value(EVENTS + "/3/ticket-types"));
    }

    @Test
    void anUpdatedEventHasTheSameLinksAsAFetchedOne() throws Exception {
        mockMvc.perform(put("/api/events/2").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.length()").value(4))
                .andExpect(jsonPath("$._links.self.href").value(EVENTS + "/2"))
                .andExpect(jsonPath("$._links.events.href").value(EVENTS))
                .andExpect(jsonPath("$._links.ticket-types.href").value(EVENTS + "/2/ticket-types"))
                .andExpect(jsonPath("$._links.claim-ticket.href").value(EVENTS + "/2/claims"));
    }

    @Test
    void listsEventsWithLinksWhenAskedForHal() throws Exception {
        mockMvc.perform(get("/api/events").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaTypes.HAL_JSON))
                .andExpect(jsonPath("$._embedded.events.length()").value(2))
                .andExpect(jsonPath("$._embedded.events[0]._links.length()").value(1))
                .andExpect(jsonPath("$._embedded.events[0]._links.self.href").value(EVENTS + "/1"))
                .andExpect(jsonPath("$._embedded.events[1]._links.self.href").value(EVENTS + "/2"))
                .andExpect(jsonPath("$._links.length()").value(1))
                .andExpect(jsonPath("$._links.self.href").value(EVENTS));
    }

    @ParameterizedTest
    @ValueSource(strings = {"application/json", "*/*"})
    void listsEventsAsAPlainArrayForOtherClients(String accept) throws Exception {
        mockMvc.perform(get("/api/events").header("Accept", accept))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Highlife Night"));
    }

    private void moveEvent2To(String startsAt) throws Exception {
        mockMvc.perform(TestRequests.moveEvent2To(startsAt)).andExpect(status().isOk());
    }
}
