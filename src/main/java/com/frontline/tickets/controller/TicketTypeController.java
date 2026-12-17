package com.frontline.tickets.controller;

import com.frontline.tickets.dto.TicketTypeRequest;
import com.frontline.tickets.dto.TicketTypeResponse;
import com.frontline.tickets.service.ClaimService;
import com.frontline.tickets.service.TicketTypeService;
import jakarta.validation.Valid;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.MediaTypes;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;

@RestController
@RequestMapping("/api/events/{eventId}/ticket-types")
public class TicketTypeController {

    private final TicketTypeService service;
    private final ClaimService claimService;

    public TicketTypeController(TicketTypeService service, ClaimService claimService) {
        this.service = service;
        this.claimService = claimService;
    }

    @GetMapping
    public List<TicketTypeResponse> list(@PathVariable Long eventId) { return service.listForEvent(eventId); }

    // Used only when the client sends "Accept: application/hal+json"
    @GetMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public CollectionModel<EntityModel<TicketTypeResponse>> listWithLinks(@PathVariable Long eventId) {
        List<EntityModel<TicketTypeResponse>> types = service.listForEvent(eventId).stream()
                .map(this::withSelfAndClaimLinks)
                .toList();
        CollectionModel<EntityModel<TicketTypeResponse>> body = CollectionModel.of(types);
        body.add(linkTo(TicketTypeController.class, eventId).withSelfRel());
        body.add(linkTo(EventController.class).slash(eventId).withRel("event"));
        return body;
    }

    @GetMapping("/{id}")
    public EntityModel<TicketTypeResponse> get(@PathVariable Long eventId, @PathVariable Long id) {
        TicketTypeResponse type = service.get(eventId, id);
        return withAllLinks(type);
    }

    @PostMapping
    public ResponseEntity<EntityModel<TicketTypeResponse>> create(@PathVariable Long eventId,
                                                                  @Valid @RequestBody TicketTypeRequest request) {
        TicketTypeResponse created = service.create(eventId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(withAllLinks(created));
    }

    @PutMapping("/{id}")
    public EntityModel<TicketTypeResponse> update(@PathVariable Long eventId, @PathVariable Long id,
                                                  @Valid @RequestBody TicketTypeRequest request) {
        TicketTypeResponse updated = service.update(eventId, id, request);
        return withAllLinks(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long eventId, @PathVariable Long id) {
        service.delete(eventId, id);
        return ResponseEntity.noContent().build();
    }

    private EntityModel<TicketTypeResponse> withSelfAndClaimLinks(TicketTypeResponse type) {
        EntityModel<TicketTypeResponse> body = EntityModel.of(type);
        body.add(linkTo(TicketTypeController.class, type.eventId()).slash(type.id()).withSelfRel());
        if (claimService.hasPlacesLeft(type)) {
            body.add(linkTo(ClaimController.class, type.eventId()).withRel("claim-ticket"));
        }
        return body;
    }

    private EntityModel<TicketTypeResponse> withAllLinks(TicketTypeResponse type) {
        EntityModel<TicketTypeResponse> body = withSelfAndClaimLinks(type);
        body.add(linkTo(EventController.class).slash(type.eventId()).withRel("event"));
        body.add(linkTo(TicketTypeController.class, type.eventId()).withRel("ticket-types"));
        return body;
    }
}
