package dev.m3.lab.progress.application.port.out;

public interface UpdateWbsPort {

    void updateProgress(long nodeId, int progress);
}
