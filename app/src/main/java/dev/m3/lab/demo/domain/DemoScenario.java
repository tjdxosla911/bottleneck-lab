package dev.m3.lab.demo.domain;

import java.time.Duration;
import java.util.Locale;

/** What a live demo run does to the demo server. */
public enum DemoScenario {

    /** Lab 1: 1,000 people order 100 units at once while visitors keep opening the product page. */
    EVENT_OPEN(1_000, 20, Duration.ofSeconds(35)),

    /** Lab 2: 20 people download the Excel export at once while others keep using a normal screen. */
    EXCEL_RUSH(20, 5, Duration.ofSeconds(60));

    private final int rushUsers;
    private final int screenPerSecond;
    private final Duration length;

    DemoScenario(int rushUsers, int screenPerSecond, Duration length) {
        this.rushUsers = rushUsers;
        this.screenPerSecond = screenPerSecond;
        this.length = length;
    }

    public int rushUsers() { return rushUsers; }
    public int screenPerSecond() { return screenPerSecond; }
    public Duration length() { return length; }

    public static DemoScenario from(String value) {
        return valueOf(value.replace('-', '_').toUpperCase(Locale.ROOT));
    }
}
