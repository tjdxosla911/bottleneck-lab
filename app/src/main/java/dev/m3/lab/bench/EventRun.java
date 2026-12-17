package dev.m3.lab.bench;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** One Lab 1 k6 run (bench/event-open.js + final DB state from run-event.sh). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EventRun(
        String lab,
        String variant,
        int users,
        String at,
        Integer stock,
        Integer ordered,
        Integer soldOut,
        Integer orderError,
        Integer orderUnfinished,
        Integer ordersInDb,
        Integer oversold,
        Long orderP95Ms,
        Long pageP50Ms,
        Long pageP95Ms,
        Integer pageFail,
        Long dbWaitingMax) {
}
