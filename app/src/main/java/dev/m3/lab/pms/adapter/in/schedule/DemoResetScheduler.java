package dev.m3.lab.pms.adapter.in.schedule;

import dev.m3.lab.pms.application.port.in.ResetDemoUseCase;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** Visitors change the demo project freely; it goes back to its starting point on startup and every hour. */
@Configuration
@EnableScheduling
public class DemoResetScheduler {

    private final ResetDemoUseCase reset;

    public DemoResetScheduler(ResetDemoUseCase reset) {
        this.reset = reset;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        reset.reset();
    }

    @Scheduled(cron = "0 0 * * * *", zone = "Asia/Seoul")
    public void hourly() {
        reset.reset();
    }
}
