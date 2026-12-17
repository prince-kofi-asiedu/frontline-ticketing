package com.frontline.tickets.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;

public record Claim(Long id,
                    String idempotencyKey ,
                    Long eventId,
                    Long ticketTypeId,
                    String buyerName,
                    String buyerEmail,
                    String eventName,
                    String venue,
                    LocalDateTime startsAt,
                    String ticketTypeName,
                    BigDecimal price,
                    Instant claimedAt) { }
