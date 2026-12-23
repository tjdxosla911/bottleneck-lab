package dev.m3.lab.dealer.domain;

/** One line of the dealer main screen: this month's payments, the crew, who is on site today, jobs started. */
public record DealerRow(int id, String name, String region, long paidAmount, long paidCount, long waitAmount,
                        long techs, long helpers, long onSiteToday, long jobsThisMonth) { }
