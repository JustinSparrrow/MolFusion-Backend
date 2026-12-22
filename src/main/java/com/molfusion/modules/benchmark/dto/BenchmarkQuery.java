package com.molfusion.modules.benchmark.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Objects;

public record BenchmarkQuery(
        @NotNull @Pattern(regexp = "LIGAND_BASED|STRUCTURE_BASED") String taskType,
        @Size(max = 100) String method, @Size(max = 100) String q,
        @Min(1) Integer page, @Min(1) @Max(100) Integer size) {
    public BenchmarkQuery {
        method = Objects.toString(method, "").strip();
        q = Objects.toString(q, "").strip();
        page = Objects.requireNonNullElse(page, 1);
        size = Objects.requireNonNullElse(size, 12);
    }

    public long offset() {
        return (page - 1L) * size;
    }
}
