package dev.m3.lab.global.variant;

import java.util.Locale;

/** Which side of the experiment a request runs on. */
public enum Variant {
    BEFORE, AFTER;

    public static Variant from(String value) {
        return valueOf(value.toUpperCase(Locale.ROOT));
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
