package dev.m3.lab.dealer.domain;

/** The public demo runs a limited number of queries at once; the rest are told to retry. */
public class DashboardBusy extends RuntimeException {

    public DashboardBusy(String message) {
        super(message);
    }
}
