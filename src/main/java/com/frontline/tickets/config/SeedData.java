package com.frontline.tickets.config;

import com.frontline.tickets.model.Event;
import com.frontline.tickets.model.TicketType;
import com.frontline.tickets.repository.EventRepository;
import com.frontline.tickets.repository.TicketTypeRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

@Configuration
public class SeedData {

    @Bean
    @Order(1)
    public CommandLineRunner seedEvents(EventRepository events) {
        return args -> {
            events.save(new Event(null, "Highlife Night", "Accra Arena",
                    LocalDateTime.of(2026, 12, 19, 20, 0)));
            events.save(new Event(null, "Tech in Kumasi", "Kumasi City Hall",
                    LocalDateTime.of(2027, 1, 23, 9, 0)));
        };
    }

    @Bean
    @Order(2)
    public CommandLineRunner seedTicketTypes(TicketTypeRepository ticketTypes) {
        return args -> {
            ticketTypes.save(new TicketType(null, 1L, "General admission",
                    new BigDecimal("150.00"), 500));
            ticketTypes.save(new TicketType(null, 1L, "Early bird",
                    new BigDecimal("100.00"), 50));
            ticketTypes.save(new TicketType(null, 2L, "Conference pass",
                    new BigDecimal("300.00"), 5));
        };
    }
}
