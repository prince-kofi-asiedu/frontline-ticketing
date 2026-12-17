package com.frontline.tickets;

import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

// The links and the errors in claim responses. Event 2 has one ticket type (id 3).
@SpringBootTest
@Import(FixedClockConfig.class)
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ClaimApiTest {

    private static final String CLAIMS = "/api/events/2/claims";
    private static final String FIRST_CLAIM = "http://localhost/api/events/2/claims/1";
    private static final String STARTED = "Event 2 has already started, so ticket sales are closed";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void aNewClaimLinksToItselfAndTheNextSteps() throws Exception {
        claim("key-1")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", FIRST_CLAIM))
                .andExpect(jsonPath("$.ticketTypeName").value("Conference pass"))
                .andExpect(jsonPath("$._links.length()").value(3))
                .andExpect(jsonPath("$._links.self.href").value(FIRST_CLAIM))
                .andExpect(jsonPath("$._links.claim-ticket.href").value(endsWith(CLAIMS)))
                .andExpect(jsonPath("$._links.ticket-types.href")
                        .value(endsWith("/api/events/2/ticket-types")));
    }

    @Test
    void aRetryLinksToTheFirstClaim() throws Exception {
        claim("key-1");
        claim("key-1")
                .andExpect(status().isOk())
                .andExpect(header().string("Location", FIRST_CLAIM))
                .andExpect(jsonPath("$._links.self.href").value(FIRST_CLAIM));
    }

    @Test
    void aSoldOutEventOffersNoNextSteps() throws Exception {
        TestRequests.sellOutEvent2(mockMvc);

        mockMvc.perform(get(CLAIMS + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.length()").value(1))
                .andExpect(jsonPath("$._links.self.href").value(FIRST_CLAIM));
        mockMvc.perform(get(CLAIMS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.length()").value(1))
                .andExpect(jsonPath("$._links.self.href").value(endsWith(CLAIMS)));
    }

    @Test
    void aClaimForADeletedEventLinksOnlyToItself() throws Exception {
        claim("key-1");
        mockMvc.perform(delete("/api/events/2")).andExpect(status().isNoContent());

        mockMvc.perform(get(CLAIMS + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.length()").value(1))
                .andExpect(jsonPath("$._links.self.href").value(FIRST_CLAIM));
    }

    @Test
    void claimingIsStillOfferedWhenAnotherTicketTypeHasPlaces() throws Exception {
        TestRequests.sellOutEvent2(mockMvc);
        mockMvc.perform(post("/api/events/2/ticket-types").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"VIP\",\"price\":450.00,\"capacity\":1}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get(CLAIMS + "/1"))
                .andExpect(jsonPath("$._links.claim-ticket.href").value(endsWith(CLAIMS)));
    }

    @Test
    void listsClaimsWithLinks() throws Exception {
        claim("key-1");

        mockMvc.perform(get(CLAIMS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.claims.length()").value(1))
                .andExpect(jsonPath("$._embedded.claims[0]._links.length()").value(1))
                .andExpect(jsonPath("$._embedded.claims[0]._links.self.href").value(FIRST_CLAIM))
                .andExpect(jsonPath("$._links.length()").value(3))
                .andExpect(jsonPath("$._links.claim-ticket.href").value(endsWith(CLAIMS)));
    }

    @Test
    void claimResponsesNeverShowTheEmailOrTheKey() throws Exception {
        claim("key-1")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.buyerEmail").doesNotExist())
                .andExpect(jsonPath("$.idempotencyKey").doesNotExist());
        claim("key-1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.buyerEmail").doesNotExist())
                .andExpect(jsonPath("$.idempotencyKey").doesNotExist());
        mockMvc.perform(get(CLAIMS + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.buyerEmail").doesNotExist())
                .andExpect(jsonPath("$.idempotencyKey").doesNotExist());
        mockMvc.perform(get(CLAIMS))
                .andExpect(jsonPath("$._embedded.claims[0].id").value(1))
                .andExpect(jsonPath("$._embedded.claims[0].buyerEmail").doesNotExist())
                .andExpect(jsonPath("$._embedded.claims[0].idempotencyKey").doesNotExist());
    }

    @Test
    void anEventWithNoClaimsStillOffersClaiming() throws Exception {
        mockMvc.perform(get(CLAIMS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded").doesNotExist())
                .andExpect(jsonPath("$._links.claim-ticket.href").value(endsWith(CLAIMS)));
    }

    @Test
    void refusesAClaimWhenSoldOut() throws Exception {
        TestRequests.sellOutEvent2(mockMvc);

        claim("key-after-sell-out")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.timestamp").value("2026-12-01T12:00:00Z"))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Ticket type 3 is sold out for event 2"));
    }

    @Test
    void aRetryAfterSellingOutReturnsTheFirstClaim() throws Exception {
        TestRequests.sellOutEvent2(mockMvc);

        claim("key-1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void aRetryAfterTheEventIsDeletedReturnsTheFirstClaim() throws Exception {
        claim("key-1");
        mockMvc.perform(delete("/api/events/2")).andExpect(status().isNoContent());

        claim("key-1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void aClaimKeepsWhatTheBuyerWasSoldAfterTheTicketTypeChanges() throws Exception {
        claim("key-1");
        mockMvc.perform(put("/api/events/2/ticket-types/3").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Late pass\",\"price\":450.00,\"capacity\":5}"))
                .andExpect(status().isOk());

        mockMvc.perform(get(CLAIMS + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketTypeName").value("Conference pass"))
                .andExpect(jsonPath("$.price").value(300.00));
    }

    @Test
    void refusesAKeyReusedWithDifferentDetails() throws Exception {
        claim("key-1");

        mockMvc.perform(post(CLAIMS)
                        .header(TestRequests.IDEMPOTENCY_KEY_HEADER, "key-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TestRequests.CLAIM_BODY.replace("Ama Mensah", "Kofi Boateng")))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.message")
                        .value("This Idempotency-Key was already used with different details"));
        mockMvc.perform(get(CLAIMS))
                .andExpect(jsonPath("$._embedded.claims.length()").value(1));
    }

    @ParameterizedTest
    @CsvSource({"1, 3, ama@example.com", "2, 1, ama@example.com", "2, 3, kofi@example.com"})
    void refusesAKeyReusedForAnotherEventTicketTypeOrEmail(
            long eventId, long ticketTypeId, String buyerEmail) throws Exception {
        claim("key-1");

        mockMvc.perform(post("/api/events/" + eventId + "/claims")
                        .header(TestRequests.IDEMPOTENCY_KEY_HEADER, "key-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ticketTypeId":%d,"buyerName":"Ama Mensah","buyerEmail":"%s"}
                                """.formatted(ticketTypeId, buyerEmail)))
                .andExpect(status().is(422));
    }

    @Test
    void doesNotFindAnUnknownClaim() throws Exception {
        mockMvc.perform(get(CLAIMS + "/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Claim 99 not found for event 2"));
    }

    @Test
    void doesNotFindAnotherEventsClaim() throws Exception {
        claim("key-1");

        mockMvc.perform(get("/api/events/1/claims/1")).andExpect(status().isNotFound());
    }

    @Test
    void doesNotListClaimsForAnUnknownEvent() throws Exception {
        mockMvc.perform(get("/api/events/99/claims"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Event 99 not found"));
    }

    @Test
    void rejectsABlankKey() throws Exception {
        claim(" ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.Idempotency-Key").value("must not be blank"));
    }

    @Test
    void rejectsAMissingKey() throws Exception {
        mockMvc.perform(post(CLAIMS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TestRequests.CLAIM_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.Idempotency-Key").value("is required"));
    }

    @Test
    void rejectsAClaimWithoutItsDetails() throws Exception {
        mockMvc.perform(post(CLAIMS)
                        .header(TestRequests.IDEMPOTENCY_KEY_HEADER, "key-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.ticketTypeId").exists())
                .andExpect(jsonPath("$.fields.buyerName").exists())
                .andExpect(jsonPath("$.fields.buyerEmail").exists());
    }

    @ParameterizedTest
    @CsvSource({"99, Event 99 not found", "1, Ticket type 3 not found for event 1"})
    void refusesAClaimForAnUnknownEventOrAnotherEventsTicketType(long eventId, String message)
            throws Exception {
        mockMvc.perform(post("/api/events/" + eventId + "/claims")
                        .header(TestRequests.IDEMPOTENCY_KEY_HEADER, "key-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TestRequests.CLAIM_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(message));
    }

    @Test
    void refusesAClaimAfterTheEventStarts() throws Exception {
        moveEvent2To(TestRequests.BEFORE_NOW);

        claim("key-1")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(STARTED));
        mockMvc.perform(get(CLAIMS))
                .andExpect(jsonPath("$._embedded").doesNotExist());
    }

    @Test
    void refusesAClaimAtTheMomentTheEventStarts() throws Exception {
        moveEvent2To("2026-12-01T12:00:00");

        claim("key-1")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(STARTED));
    }

    @Test
    void issuesATicketOneSecondBeforeTheEventStarts() throws Exception {
        moveEvent2To("2026-12-01T12:00:01");

        claim("key-1").andExpect(status().isCreated());
    }

    @Test
    void aRetryAfterTheEventStartsReturnsTheFirstClaim() throws Exception {
        claim("key-1");
        moveEvent2To(TestRequests.BEFORE_NOW);

        claim("key-1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void aClaimForAStartedEventLinksOnlyToItself() throws Exception {
        claim("key-1");
        moveEvent2To(TestRequests.BEFORE_NOW);

        mockMvc.perform(get(CLAIMS + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.length()").value(1))
                .andExpect(jsonPath("$._links.self.href").value(FIRST_CLAIM));
    }

    @Test
    void aSoldOutEventThatHasStartedIsRefusedAsStarted() throws Exception {
        TestRequests.sellOutEvent2(mockMvc);
        moveEvent2To(TestRequests.BEFORE_NOW);

        claim("key-after-sell-out")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(STARTED));
    }

    private ResultActions claim(String key) throws Exception {
        return mockMvc.perform(TestRequests.claimForEvent2(key));
    }

    private void moveEvent2To(String startsAt) throws Exception {
        mockMvc.perform(TestRequests.moveEvent2To(startsAt)).andExpect(status().isOk());
    }
}
