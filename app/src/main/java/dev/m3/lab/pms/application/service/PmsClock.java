package dev.m3.lab.pms.application.service;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Component
public class PmsClock {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    public LocalDate today() {
        return LocalDate.now(SEOUL);
    }

    public LocalDateTime now() {
        return LocalDateTime.now(SEOUL);
    }
}
