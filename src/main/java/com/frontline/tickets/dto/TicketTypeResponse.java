package com.frontline.tickets.dto;

import org.springframework.hateoas.server.core.Relation;

import java.math.BigDecimal;

@Relation(collectionRelation = "ticket-types")
public record TicketTypeResponse(Long id, Long eventId, String name, BigDecimal price, int capacity) {
}
