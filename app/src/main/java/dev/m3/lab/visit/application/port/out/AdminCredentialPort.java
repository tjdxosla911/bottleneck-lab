package dev.m3.lab.visit.application.port.out;

import dev.m3.lab.visit.domain.PasswordHash;

import java.util.Optional;

public interface AdminCredentialPort {

    Optional<PasswordHash> load();

    void save(PasswordHash hash);
}
