package dev.m3.lab.dealer.domain;

/** How much data the lab currently holds. */
public record DataSize(long dealers, long jobs, long assignments, long payments, long paymentsThisMonth) { }
