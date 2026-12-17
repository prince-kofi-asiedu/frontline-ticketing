package com.frontline.tickets.dto;

import org.springframework.hateoas.server.core.Relation;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

@Relation(collectionRelation = "claims")
public record ClaimResponse(Long id,
                            String idempotencyKey,
                            Long eventId,
                            String eventName,
                            String venue,
                            LocalDateTime startsAt,
                            Long ticketTypeId,
                            String ticketTypeName,
                            BigDecimal price,
                            String buyerName,
                            String buyerEmail,
                            Instant claimedAt
                            ) { }
