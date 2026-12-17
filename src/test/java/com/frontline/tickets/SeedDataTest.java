package com.frontline.tickets;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.frontline.tickets.config.SeedData;
import com.frontline.tickets.model.Event;
import com.frontline.tickets.model.TicketType;
import com.frontline.tickets.repository.EventRepository;
import com.frontline.tickets.repository.TicketTypeRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class SeedDataTest {

    private final EventRepository events = new EventRepository();
    private final TicketTypeRepository ticketTypes = new TicketTypeRepository();

    @Test
    void ticketTypesBelongToTheirEventsWhateverIdsTheEventsGet() throws Exception {
        events.save(new Event(null, "Earlier event", "Accra", LocalDateTime.of(2027, 1, 1, 9, 0)));

        new SeedData().seed(events, ticketTypes).run();

        assertEquals(List.of("General admission", "Early bird"), ticketTypesOf("Highlife Night"));
        assertEquals(List.of("Conference pass"), ticketTypesOf("Tech in Kumasi"));
    }

    private List<String> ticketTypesOf(String eventName) {
        Long eventId = events.findAll().stream()
                .filter(event -> event.name().equals(eventName))
                .findFirst().orElseThrow().id();
        return ticketTypes.findByEventId(eventId).stream().map(TicketType::name).toList();
    }
}
