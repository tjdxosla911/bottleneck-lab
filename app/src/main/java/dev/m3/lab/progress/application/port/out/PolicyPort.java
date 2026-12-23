package dev.m3.lab.progress.application.port.out;

import dev.m3.lab.progress.domain.ProgressPolicy;
import dev.m3.lab.progress.domain.StatusMapping;

import java.util.List;

public interface PolicyPort {

    ProgressPolicy activePolicy(long projectId);

    List<ProgressPolicy> allPolicies();

    StatusMapping mapping(long projectId);
}
