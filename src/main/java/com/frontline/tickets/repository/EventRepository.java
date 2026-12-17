package com.frontline.tickets.repository;

import com.frontline.tickets.model.Event;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class EventRepository {

    private final Map<Long, Event> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public List<Event> findAll() {
        return store.values().stream().sorted(Comparator.comparing(Event::getId)).toList();
    }

    public Optional<Event> findById(Long id) { return Optional.ofNullable(store.get(id)); }

    public boolean existsById(Long id) { return store.containsKey(id); }

    public Event save(Event e) {
        Long id = e.getId() != null ? e.getId() : sequence.incrementAndGet();
        Event saved = new Event(id, e.getName(), e.getVenue(), e.getStartsAt());
        store.put(id, saved);
        return saved;
    }

    public void deleteById(Long id) { store.remove(id); }
}
