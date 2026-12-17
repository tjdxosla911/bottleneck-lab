package dev.m3.lab.global.variant;

/** Implemented by every use case that has a BEFORE and an AFTER implementation. */
public interface VariantSpecific {
    Variant variant();
}
