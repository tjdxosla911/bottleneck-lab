package dev.m3.lab.visit.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "admin_credential")
class AdminCredentialJpa {

    /** Always 1: there is one admin. */
    @Id
    Short id;

    @Column(nullable = false)
    String salt;

    @Column(nullable = false)
    String hash;

    @Column(nullable = false)
    int iterations;

    @Column(name = "changed_at", nullable = false)
    Instant changedAt;

    protected AdminCredentialJpa() { }

    AdminCredentialJpa(String salt, String hash, int iterations, Instant changedAt) {
        this.id = 1;
        this.salt = salt;
        this.hash = hash;
        this.iterations = iterations;
        this.changedAt = changedAt;
    }
}
