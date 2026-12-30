package dev.m3.lab.visit.adapter.out.persistence;

import dev.m3.lab.visit.application.port.out.AdminCredentialPort;
import dev.m3.lab.visit.domain.PasswordHash;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

@Component
class AdminCredentialAdapter implements AdminCredentialPort {

    private static final short ONLY = 1;

    private final AdminCredentialRepository repository;

    AdminCredentialAdapter(AdminCredentialRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<PasswordHash> load() {
        return repository.findById(ONLY).map(j -> new PasswordHash(j.salt, j.hash, j.iterations));
    }

    @Override
    public void save(PasswordHash h) {
        repository.save(new AdminCredentialJpa(h.salt(), h.hash(), h.iterations(), Instant.now()));
    }
}
