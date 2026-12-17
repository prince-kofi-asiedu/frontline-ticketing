package com.frontline.tickets.controller;

import com.frontline.tickets.dto.ClaimRequest;
import com.frontline.tickets.dto.ClaimResponse;
import com.frontline.tickets.dto.ClaimResult;
import com.frontline.tickets.exception.InvalidIdempotencyKeyException;
import com.frontline.tickets.service.ClaimService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/events/{eventId}/claims")
public class ClaimController {
    private ClaimService claimService;

    public ClaimController(ClaimService claimService) { this.claimService = claimService; }

    @GetMapping
    public List<ClaimResponse> list(@PathVariable Long eventId) {
        return claimService.listForEvent(eventId);
    }

    @GetMapping("/{id}")
    public ClaimResponse get(@PathVariable Long eventId, @PathVariable Long id) { return claimService.get(eventId, id); }

    @PostMapping
    public ResponseEntity<ClaimResponse> create(@PathVariable Long eventId,
                                                @RequestHeader("Idempotency-Key") String key,
                                                @Valid @RequestBody ClaimRequest request) {
        if (key.isBlank()) {
            throw new InvalidIdempotencyKeyException();
        }
        ClaimResult result = claimService.claim(eventId, key, request);
        if (!result.created()) {
            return ResponseEntity.ok(result.claim());
        }
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(result.claim().id()).toUri();
        return ResponseEntity.created(location).body(result.claim());
    }



}
