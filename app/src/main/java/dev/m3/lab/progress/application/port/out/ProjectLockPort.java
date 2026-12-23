package dev.m3.lab.progress.application.port.out;

/**
 * Serializes recalculation per project for the current transaction.
 * Two children saved at the same moment would otherwise both rewrite their parent from stale sibling values.
 */
public interface ProjectLockPort {

    void lock(long projectId);
}
