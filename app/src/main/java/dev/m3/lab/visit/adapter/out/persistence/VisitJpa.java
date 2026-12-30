package dev.m3.lab.visit.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "visit_log")
class VisitJpa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false)
    Instant at;

    @Column(nullable = false)
    LocalDate day;

    @Column(nullable = false)
    String ip;

    String country;
    String city;

    @Column(nullable = false)
    String path;

    String referrer;

    @Column(name = "referrer_host")
    String referrerHost;

    @Column(name = "user_agent")
    String userAgent;

    @Column(nullable = false)
    boolean bot;

    @Column(nullable = false)
    String kind;

    String action;
    String result;

    protected VisitJpa() { }

    VisitJpa(Instant at, LocalDate day, String ip, String country, String city, String path, String referrer,
             String referrerHost, String userAgent, boolean bot, String kind, String action, String result) {
        this.at = at;
        this.day = day;
        this.ip = ip;
        this.country = country;
        this.city = city;
        this.path = path;
        this.referrer = referrer;
        this.referrerHost = referrerHost;
        this.userAgent = userAgent;
        this.bot = bot;
        this.kind = kind;
        this.action = action;
        this.result = result;
    }
}
