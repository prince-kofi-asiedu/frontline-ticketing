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
import org.springframework.test.web.servlet.ResultActions;

// The links in ticket type responses. Event 2 has one ticket type (id 3) with 5 places.
@SpringBootTest
@Import(FixedClockConfig.class)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class TicketTypeLinksApiTest {

    private static final String EVENT = "http://localhost/api/events/2";
    private static final String TYPES = EVENT + "/ticket-types";
    private static final String CLAIMS = EVENT + "/claims";
    private static final String BODY = "{\"name\":\"VIP\",\"price\":450.00,\"capacity\":40}";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void aTicketTypeWithPlacesLinksToClaiming() throws Exception {
        expectAllLinks(mockMvc.perform(get("/api/events/2/ticket-types/3"))
                .andExpect(status().isOk()), 3);
    }

    @Test
    void aNewTicketTypeLinksToClaiming() throws Exception {
        expectAllLinks(addVip().andExpect(header().string("Location", TYPES + "/4")), 4);
    }

    @Test
    void anUpdatedTicketTypeHasTheSameLinksAsAFetchedOne() throws Exception {
        expectAllLinks(mockMvc.perform(put("/api/events/2/ticket-types/3")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk()), 3);
    }

    @Test
    void onlyTheFullTicketTypeStopsOfferingClaiming() throws Exception {
        addVip();
        fillTicketType3();

        mockMvc.perform(get("/api/events/2/ticket-types/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.length()").value(3))
                .andExpect(jsonPath("$._links.claim-ticket").doesNotExist());
        mockMvc.perform(get("/api/events/2/ticket-types/4"))
                .andExpect(jsonPath("$._links.claim-ticket.href").value(CLAIMS));
        mockMvc.perform(get("/api/events/2/ticket-types").accept(MediaTypes.HAL_JSON))
                .andExpect(jsonPath("$._embedded.ticket-types[0].id").value(3))
                .andExpect(jsonPath("$._embedded.ticket-types[0]._links.claim-ticket")
                        .doesNotExist())
                .andExpect(jsonPath("$._embedded.ticket-types[1].id").value(4))
                .andExpect(jsonPath("$._embedded.ticket-types[1]._links.claim-ticket.href")
                        .value(CLAIMS));
    }

    @Test
    void aTicketTypeForAStartedEventDoesNotOfferClaiming() throws Exception {
        moveEvent2To("2026-11-30T09:00:00");

        mockMvc.perform(get("/api/events/2/ticket-types/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.length()").value(3))
                .andExpect(jsonPath("$._links.claim-ticket").doesNotExist());
        mockMvc.perform(get("/api/events/2/ticket-types").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.ticket-types[0].id").value(3))
                .andExpect(jsonPath("$._embedded.ticket-types[0]._links.claim-ticket")
                        .doesNotExist());
    }

    @Test
    void listsTicketTypesWithLinksWhenAskedForHal() throws Exception {
        mockMvc.perform(get("/api/events/2/ticket-types").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaTypes.HAL_JSON))
                .andExpect(jsonPath("$._embedded.ticket-types.length()").value(1))
                .andExpect(jsonPath("$._embedded.ticket-types[0]._links.length()").value(2))
                .andExpect(jsonPath("$._embedded.ticket-types[0]._links.self.href")
                        .value(TYPES + "/3"))
                .andExpect(jsonPath("$._embedded.ticket-types[0]._links.claim-ticket.href")
                        .value(CLAIMS))
                .andExpect(jsonPath("$._links.length()").value(2))
                .andExpect(jsonPath("$._links.self.href").value(TYPES))
                .andExpect(jsonPath("$._links.event.href").value(EVENT));
    }

    @ParameterizedTest
    @ValueSource(strings = {"application/json", "*/*"})
    void listsTicketTypesAsAPlainArrayForOtherClients(String accept) throws Exception {
        mockMvc.perform(get("/api/events/1/ticket-types").header("Accept", accept))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].capacity").value(500));
    }

    private void expectAllLinks(ResultActions response, int id) throws Exception {
        response.andExpect(jsonPath("$._links.length()").value(4))
                .andExpect(jsonPath("$._links.self.href").value(TYPES + "/" + id))
                .andExpect(jsonPath("$._links.event.href").value(EVENT))
                .andExpect(jsonPath("$._links.ticket-types.href").value(TYPES))
                .andExpect(jsonPath("$._links.claim-ticket.href").value(CLAIMS));
    }

    private ResultActions addVip() throws Exception {
        return mockMvc.perform(post("/api/events/2/ticket-types")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated());
    }

    private void fillTicketType3() throws Exception {
        for (int i = 1; i <= TestRequests.EVENT_2_PLACES; i++) {
            mockMvc.perform(TestRequests.claimForEvent2("key-" + i))
                    .andExpect(status().isCreated());
        }
    }

    private void moveEvent2To(String startsAt) throws Exception {
        mockMvc.perform(TestRequests.moveEvent2To(startsAt)).andExpect(status().isOk());
    }
}
