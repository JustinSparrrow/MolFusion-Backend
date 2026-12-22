package com.molfusion.modules.benchmark.dto;

import jakarta.validation.constraints.Pattern;
import java.util.Objects;

public record ArtifactFilters(
        @Pattern(regexp = "|MACRO|MICRO|DOCKING|SUMMARY|PRODUCT|UNPARSED|REPORT") String kind,
        @Pattern(regexp = "|INDEXED|COPY|COMBINED|SUPERSEDED|ARCHIVE_ONLY") String status) {
    public ArtifactFilters {
        kind = Objects.toString(kind, "");
        status = Objects.toString(status, "");
    }
}
