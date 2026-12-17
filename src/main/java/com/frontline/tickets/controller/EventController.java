package com.frontline.tickets.controller;

import com.frontline.tickets.dto.EventRequest;
import com.frontline.tickets.dto.EventResponse;
import com.frontline.tickets.service.ClaimService;
import com.frontline.tickets.service.EventService;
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
@RequestMapping("/api/events")
public class EventController {

    private final EventService service;
    private final ClaimService claimService;

    public EventController(EventService service, ClaimService claimService) {
        this.service = service;
        this.claimService = claimService;
    }

    @GetMapping
    public List<EventResponse> list() { return service.list(); }

    // Used only when the client sends "Accept: application/hal+json"
    @GetMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public CollectionModel<EntityModel<EventResponse>> listWithLinks() {
        List<EntityModel<EventResponse>> events = service.list().stream()
                .map(this::withSelfLink)
                .toList();
        return CollectionModel.of(events, linkTo(EventController.class).withSelfRel());
    }

    @GetMapping("/{id}")
    public EntityModel<EventResponse> get(@PathVariable Long id) {
        EventResponse event = service.get(id);
        return withAllLinks(event);
    }

    @PostMapping
    public ResponseEntity<EntityModel<EventResponse>> create(@Valid @RequestBody EventRequest request) {
        EventResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(withAllLinks(created));
    }

    @PutMapping("/{id}")
    public EntityModel<EventResponse> update(@PathVariable Long id, @Valid @RequestBody EventRequest request) {
        EventResponse updated = service.update(id, request);
        return withAllLinks(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private EntityModel<EventResponse> withSelfLink(EventResponse event) {
        EntityModel<EventResponse> body = EntityModel.of(event);
        body.add(linkTo(EventController.class).slash(event.id()).withSelfRel());
        return body;
    }

    private EntityModel<EventResponse> withAllLinks(EventResponse event) {
        EntityModel<EventResponse> body = withSelfLink(event);
        body.add(linkTo(EventController.class).withRel("events"));
        body.add(linkTo(TicketTypeController.class, event.id()).withRel("ticket-types"));

        // Only offer claiming when there is a ticket to claim
        if (claimService.canClaimForEvent(event.id())) {
            body.add(linkTo(ClaimController.class, event.id()).withRel("claim-ticket"));
        }
        return body;
    }
}
