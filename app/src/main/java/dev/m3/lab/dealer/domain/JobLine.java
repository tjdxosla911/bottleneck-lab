package dev.m3.lab.dealer.domain;

import java.time.LocalDate;

/** One of this month's jobs in the owner's list, with what it pays out and how much of that is already paid. */
public record JobLine(long id, String site, String product, LocalDate start, LocalDate end, long amount, long paid) { }
