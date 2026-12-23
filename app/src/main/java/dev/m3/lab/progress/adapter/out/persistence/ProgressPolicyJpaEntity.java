package dev.m3.lab.progress.adapter.out.persistence;

import dev.m3.lab.progress.domain.ProgressPolicy;
import dev.m3.lab.progress.domain.Weighting;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/** Published once, then only read: no setters. */
@Entity
@Table(name = "progress_policy")
class ProgressPolicyJpaEntity {

    @Id
    private Integer version;
    @Enumerated(EnumType.STRING)
    private Weighting weighting;
    private Boolean doneIsFull;
    private String note;
    private LocalDateTime publishedAt;

    protected ProgressPolicyJpaEntity() {
    }

    ProgressPolicy toDomain() {
        return new ProgressPolicy(version, weighting, doneIsFull, note);
    }
}
