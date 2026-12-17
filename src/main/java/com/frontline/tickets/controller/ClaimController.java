package com.frontline.tickets.controller;

import com.frontline.tickets.dto.ClaimRequest;
import com.frontline.tickets.dto.ClaimResponse;
import com.frontline.tickets.dto.ClaimResult;
import com.frontline.tickets.exception.InvalidIdempotencyKeyException;
import com.frontline.tickets.service.ClaimService;
import jakarta.validation.Valid;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;

@RestController
@RequestMapping("/api/events/{eventId}/claims")
public class ClaimController {
    private ClaimService claimService;

    public ClaimController(ClaimService claimService) { this.claimService = claimService; }

    @GetMapping
    public CollectionModel<EntityModel<ClaimResponse>> list(@PathVariable Long eventId) {
        List<EntityModel<ClaimResponse>> claims = claimService.listForEvent(eventId).stream()
                .map(this::withSelfLink)
                .toList();
        return CollectionModel.of(claims, linkTo(ClaimController.class, eventId).withSelfRel())
                .add(nextSteps(eventId));
    }

    @GetMapping("/{id}")
    public EntityModel<ClaimResponse> get(@PathVariable Long eventId, @PathVariable Long id) {
        return withSelfLink(claimService.get(eventId, id)).add(nextSteps(eventId));
    }

    @PostMapping
    public ResponseEntity<EntityModel<ClaimResponse>> create(@PathVariable Long eventId,
                                                             @RequestHeader("Idempotency-Key") String key,
                                                             @Valid @RequestBody ClaimRequest request) {
        if (key.isBlank()) {
            throw new InvalidIdempotencyKeyException();
        }
        ClaimResult result = claimService.claim(eventId, key, request);
        EntityModel<ClaimResponse> body = withSelfLink(result.claim()).add(nextSteps(eventId));
        if (!result.created()) {
            return ResponseEntity.ok(body);
        }
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(result.claim().id()).toUri();
        return ResponseEntity.created(location).body(body);
    }

    // One claim plus its own address
    private EntityModel<ClaimResponse> withSelfLink(ClaimResponse claim) {
        return EntityModel.of(claim,
                linkTo(ClaimController.class, claim.eventId()).slash(claim.id()).withSelfRel());
    }

    private List<Link> nextSteps(Long eventId) {
        if (!claimService.canClaimForEvent(eventId)) {
            return List.of();
        }
        return List.of(
                linkTo(ClaimController.class, eventId).withRel("claim-ticket"),
                linkTo(TicketTypeController.class, eventId).withRel("ticket-types"));
    }
}
