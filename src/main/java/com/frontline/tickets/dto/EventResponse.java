package com.frontline.tickets.dto;

import org.springframework.hateoas.server.core.Relation;

import java.time.LocalDateTime;

@Relation(collectionRelation = "events")
public record EventResponse(Long id, String name, String venue, LocalDateTime startsAt) {
}
