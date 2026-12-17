package com.frontline.tickets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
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
    void doesNotUpdateAnUnknownTicketType() throws Exception {
        mockMvc.perform(put("/api/events/1/ticket-types/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"VIP","price":450.00,"capacity":40}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Ticket type 99 not found for event 1"));
    }

    @Test
    void doesNotDeleteAnUnknownTicketType() throws Exception {
        mockMvc.perform(delete("/api/events/1/ticket-types/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Ticket type 99 not found for event 1"));
    }

    @Test
    void doesNotListTicketTypesForAnUnknownEvent() throws Exception {
        mockMvc.perform(get("/api/events/99/ticket-types"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Event 99 not found"));
    }

    @Test
    void rejectsATicketTypeWithoutACapacity() throws Exception {
        mockMvc.perform(post("/api/events/1/ticket-types")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"VIP","price":450.00}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid request"))
                .andExpect(jsonPath("$.fields.capacity").value("must not be null"));
    }
}
