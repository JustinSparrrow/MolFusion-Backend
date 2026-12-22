package com.molfusion.modules.benchmark.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Objects;

public record MetricFilters(
        @Pattern(regexp = "|MICRO|MACRO|SUMMARY|DOCKING") String scope,
        @Size(max = 100) String metricName, @Size(max = 255) String runName,
        @Size(max = 255) String target, @Pattern(regexp = "asc|desc") String sort) {
    public MetricFilters {
        scope = Objects.toString(scope, "").strip();
        metricName = Objects.toString(metricName, "").strip();
        runName = Objects.toString(runName, "").strip();
        target = Objects.toString(target, "").strip();
        sort = Objects.requireNonNullElse(sort, "desc");
    }

    public boolean comparable() {
        return !scope.isEmpty() && !metricName.isEmpty();
    }
}
