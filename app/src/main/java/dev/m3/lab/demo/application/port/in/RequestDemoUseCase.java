package dev.m3.lab.demo.application.port.in;

public interface RequestDemoUseCase {

    /** Saves a visitor's request; returns null when saved, otherwise a message for the form. */
    String submit(String name, String org, String contact, String purpose, String ip);
}
