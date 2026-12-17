package dev.m3.lab.demo.application.port.in;

import dev.m3.lab.demo.domain.DemoSample;
import dev.m3.lab.demo.domain.DemoScenario;
import dev.m3.lab.global.variant.Variant;

import java.util.function.Consumer;

/** Runs real load against the isolated demo server and reports what happens, live. */
public interface RunDemoUseCase {

    /**
     * Blocks until the run is over, calling {@code samples} for every reading.
     * @throws DemoBusyException if another run is in progress (one at a time)
     */
    void run(DemoScenario scenario, Variant variant, Consumer<DemoSample> samples);

    class DemoBusyException extends RuntimeException {
        public DemoBusyException() {
            super("a demo is already running", null, false, false);
        }
    }
}
