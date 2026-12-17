package com.frontline.tickets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class TicketTypeErrorsApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void doesNotFindAnUnknownTicketType() throws Exception {
        mockMvc.perform(get("/api/events/1/ticket-types/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Ticket type 99 not found for event 1"));
    }

    @Test
    void doesNotListTicketTypesForAnUnknownEvent() throws Exception {
        mockMvc.perform(get("/api/events/99/ticket-types"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Event 99 not found"));
    }
}
