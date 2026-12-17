package com.frontline.tickets.service;

import com.frontline.tickets.dto.*;
import com.frontline.tickets.exception.EventStartedException;
import com.frontline.tickets.exception.IdempotencyKeyReusedException;
import com.frontline.tickets.exception.InvalidIdempotencyKeyException;
import com.frontline.tickets.exception.NotFoundException;
import com.frontline.tickets.exception.SoldOutException;
import com.frontline.tickets.model.Claim;
import com.frontline.tickets.repository.ClaimRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class ClaimService {
    private final ClaimRepository claims;
    private final EventService events;
    private final TicketTypeService ticketTypes;
    private final Clock clock;

    public ClaimService(ClaimRepository claims, EventService events, TicketTypeService ticketTypes,
                        Clock clock) {
        this.claims = claims;
        this.events = events;
        this.ticketTypes = ticketTypes;
        this.clock = clock;
    }

    public synchronized ClaimResult claim(Long eventId, String key, ClaimRequest request) {
        if (key.isBlank()) {
            throw new InvalidIdempotencyKeyException();
        }
        Optional<Claim> existing = claims.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            Claim claim = existing.get();
            if (!hasSameDetails(claim, eventId, request)) {
                throw new IdempotencyKeyReusedException();
            }
            return new ClaimResult(toResponse(claim), false);
        }
        EventResponse event = events.get(eventId);
        TicketTypeResponse type = ticketTypes.get(eventId, request.ticketTypeId());

        if (hasStarted(event)) {
            throw new EventStartedException(eventId);
        }

        // Is there a place left?
        if (!hasPlacesLeft(type)) {
            throw new SoldOutException(eventId, type.id());
        }

        Claim saved = claims.add(new Claim(null, key, event.id(), event.name(), event.venue(), event.startsAt(),
                type.id(), type.name(), type.price(), request.buyerName(), request.buyerEmail(), clock.instant()));
        return new ClaimResult(toResponse(saved), true);
    }

    public ClaimResponse get(Long eventId, Long id) {
        return claims.findById(id)
                .filter(claim -> claim.eventId().equals(eventId))
                .map(ClaimService::toResponse)
                .orElseThrow(() -> new NotFoundException("Claim " + id + " not found for event " + eventId));
    }

    public List<ClaimResponse> listForEvent(Long eventId) {
        List<Claim> found = claims.findByEventId(eventId);
        if (found.isEmpty()) {
            events.get(eventId); // 404 if the event does not exist
        }
        return found.stream().map(ClaimService::toResponse).toList();
    }

    public boolean canClaimForEvent(Long eventId) {
        return events.exists(eventId)
                && !hasStarted(events.get(eventId))
                && ticketTypes.listForEvent(eventId).stream().anyMatch(this::hasPlacesLeft);
    }

    public boolean canClaim(TicketTypeResponse type) {
        return !hasStarted(events.get(type.eventId())) && hasPlacesLeft(type);
    }

    private boolean hasPlacesLeft(TicketTypeResponse type) {
        return claims.countByTicketTypeId(type.id()) < type.capacity();
    }

    // Sales close at the exact start time
    private boolean hasStarted(EventResponse event) {
        return !LocalDateTime.now(clock).isBefore(event.startsAt());
    }

    private static boolean hasSameDetails(Claim claim, Long eventId, ClaimRequest request) {
        return claim.eventId().equals(eventId)
                && claim.ticketTypeId().equals(request.ticketTypeId())
                && claim.buyerName().equals(request.buyerName())
                && claim.buyerEmail().equals(request.buyerEmail());
    }

    static ClaimResponse toResponse(Claim claim) {
        return new ClaimResponse(claim.id(), claim.idempotencyKey(), claim.eventId(), claim.eventName(), claim.venue(), claim.startsAt(),
                claim.ticketTypeId(), claim.ticketTypeName(), claim.price(), claim.buyerName(), claim.buyerEmail(), claim.claimedAt());
    }
}
