package com.molfusion.modules.benchmark;

import com.molfusion.modules.benchmark.BenchmarkVO.*;
import com.molfusion.modules.benchmark.dto.ArtifactFilters;
import com.molfusion.modules.benchmark.dto.BenchmarkQuery;
import com.molfusion.modules.benchmark.dto.MetricFilters;

/** Benchmark 的五个只读查询用例：概览、指标与排名、图表、历史产物以及已交付文件。 */
interface BenchmarkService {
    Overview overview();
    MetricPage metrics(BenchmarkQuery query, MetricFilters filters);
    Page<Figure> figures(BenchmarkQuery query);
    Page<Product> products(BenchmarkQuery query);
    Page<Artifact> artifacts(BenchmarkQuery query, ArtifactFilters filters);

    default Page<Artifact> artifacts(BenchmarkQuery query) {
        return artifacts(query, new ArtifactFilters("", ""));
    }
}
