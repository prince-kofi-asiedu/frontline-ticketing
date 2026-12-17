package com.frontline.tickets.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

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
