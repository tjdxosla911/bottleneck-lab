package dev.m3.lab.dealer.domain;

/**
 * What a dealer owner sees on opening the app: this month's jobs (done, on site now, coming up), this month's paid
 * settlement and everything still to be paid, the crew, and how many workers are on a site today.
 */
public record DealerHome(int dealerId, String name, String region, long jobsDone, long jobsDoing, long jobsPlanned,
                         long paidThisMonth, long toBePaid, long techs, long helpers, long onSiteToday) { }
