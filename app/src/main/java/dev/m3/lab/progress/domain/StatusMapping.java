package dev.m3.lab.progress.domain;

import java.util.Map;
import java.util.Optional;

/** Status name to category, per project, as configured by admins. */
public record StatusMapping(Map<String, StatusCategory> byName) {

    public Optional<StatusCategory> categoryOf(String statusName) {
        return statusName == null ? Optional.empty() : Optional.ofNullable(byName.get(statusName));
    }
}
