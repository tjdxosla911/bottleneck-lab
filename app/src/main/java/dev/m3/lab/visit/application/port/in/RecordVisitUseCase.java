package dev.m3.lab.visit.application.port.in;

import dev.m3.lab.visit.domain.Visit;

public interface RecordVisitUseCase {

    /** Fire and forget: never slows down or fails the page being served. */
    void record(Visit visit);
}
