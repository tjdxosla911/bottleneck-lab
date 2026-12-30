package dev.m3.lab.demo.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

final class DemoAccessEntities {

    private DemoAccessEntities() { }

    @Entity(name = "DemoTokenJpa")
    @Table(name = "demo_token")
    static class DemoTokenJpa {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
        @Column(name = "token_hash", nullable = false) String tokenHash;
        @Column(nullable = false) String label;
        @Column(name = "max_runs", nullable = false) int maxRuns;
        @Column(name = "used_runs", nullable = false) int usedRuns;
        @Column(name = "expires_at", nullable = false) Instant expiresAt;
        @Column(nullable = false) boolean revoked;
        @Column(name = "created_at", nullable = false) Instant createdAt;
        @Column(name = "last_used_at") Instant lastUsedAt;
        @Column(name = "request_id") Long requestId;

        protected DemoTokenJpa() { }

        DemoTokenJpa(String tokenHash, String label, int maxRuns, Instant expiresAt, Long requestId) {
            this.tokenHash = tokenHash;
            this.label = label;
            this.maxRuns = maxRuns;
            this.expiresAt = expiresAt;
            this.createdAt = Instant.now();
            this.requestId = requestId;
        }
    }

    @Entity(name = "DemoRequestJpa")
    @Table(name = "demo_request")
    static class DemoRequestJpa {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
        @Column(name = "created_at", nullable = false) Instant createdAt;
        @Column(nullable = false) String name;
        String org;
        @Column(nullable = false) String contact;
        String purpose;
        @Column(nullable = false) String ip;
        @Column(nullable = false) String status;

        protected DemoRequestJpa() { }

        DemoRequestJpa(String name, String org, String contact, String purpose, String ip, Instant createdAt) {
            this.name = name;
            this.org = org;
            this.contact = contact;
            this.purpose = purpose;
            this.ip = ip;
            this.createdAt = createdAt;
            this.status = "NEW";
        }
    }
}
