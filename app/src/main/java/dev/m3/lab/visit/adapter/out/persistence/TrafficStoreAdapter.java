package dev.m3.lab.visit.adapter.out.persistence;

import dev.m3.lab.visit.application.port.out.TrafficStorePort;
import dev.m3.lab.visit.domain.TrafficMinute;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
class TrafficStoreAdapter implements TrafficStorePort {

    private final TrafficMinuteRepository repository;

    TrafficStoreAdapter(TrafficMinuteRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(TrafficMinute m) {
        repository.save(new TrafficMinuteJpa(m.minute(), m.requests(), m.pages(), m.errors(), m.p95Ms(), m.maxMs()));
    }

    @Override
    public List<TrafficMinute> between(Instant from, Instant to) {
        return repository.findByMinuteGreaterThanEqualAndMinuteLessThanOrderByMinuteAsc(from, to).stream()
                .map(j -> new TrafficMinute(j.minute, j.requests, j.pages, j.errors, j.p95Ms, j.maxMs)).toList();
    }

    @Override
    public long deleteBefore(Instant before) {
        return repository.deleteBefore(before);
    }
}
