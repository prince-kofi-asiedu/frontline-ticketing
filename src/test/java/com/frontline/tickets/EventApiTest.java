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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

// The current contract for events. These tests must stay green.
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class EventApiTest {

    private static final String BODY =
            "{\"name\":\"Afrobeats Live\",\"venue\":\"Cape Coast Castle grounds\","
                    + "\"startsAt\":\"2027-03-06T18:00:00\"}";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listsEvents() throws Exception {
        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Highlife Night"));
    }

    @Test
    void createsAnEvent() throws Exception {
        mockMvc.perform(post("/api/events").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/events/3")))
                .andExpect(jsonPath("$.venue").value("Cape Coast Castle grounds"));
        mockMvc.perform(get("/api/events/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Afrobeats Live"));
    }

    @Test
    void updatesAnEvent() throws Exception {
        mockMvc.perform(put("/api/events/2").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.name").value("Afrobeats Live"));
        mockMvc.perform(get("/api/events/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Afrobeats Live"))
                .andExpect(jsonPath("$.venue").value("Cape Coast Castle grounds"));
    }

    @Test
    void deletesAnEvent() throws Exception {
        mockMvc.perform(delete("/api/events/2")).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/events/2")).andExpect(status().isNotFound());
    }

    @Test
    void rejectsAnInvalidEvent() throws Exception {
        mockMvc.perform(post("/api/events").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"venue\":\"Accra\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.name").exists())
                .andExpect(jsonPath("$.fields.startsAt").exists());
    }
}
