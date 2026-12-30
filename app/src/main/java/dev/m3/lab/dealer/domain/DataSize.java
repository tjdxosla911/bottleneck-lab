package dev.m3.lab.dealer.domain;

/** How much data the lab currently holds; years = job history kept per dealer. */
public record DataSize(long dealers, long years, long jobs, long assignments, long payments) { }
