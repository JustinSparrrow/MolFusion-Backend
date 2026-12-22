package com.molfusion.modules.benchmark;

import java.util.List;

/** 历史结果的只读投影。路径保留媒体目录下的原始相对 URL。 */
public final class BenchmarkVO {
    private BenchmarkVO() {}

    public record Overview(List<Summary> methods, List<TaskTotal> taskTotals,
                           List<String> scopes, List<String> metricNames) {}
    public record Summary(String taskType, String method, long metrics, long figures, long products) {}
    public record TaskTotal(String taskType, long metrics, long figures, long products) {}

    public record Page<T>(List<T> records, long total, int page, int size) {}
    public record MetricPage(List<Metric> records, long total, int page, int size,
                             Options options, List<Rank> ranking) {}
    public record Options(List<String> scopes, List<String> metricNames,
                          List<String> runNames, List<String> targets) {}
    public record Rank(String method, double average, long count) {}

    public record Metric(String code, String taskType, String method, String runName, Integer roundNo,
                         String scope, String target, String metricName, Double value, String text,
                         String sourceFile) {}
    public record Figure(String code, String taskType, String method, String title, String scope, String filePath) {}
    public record Product(String code, String taskType, String method, String target, String label,
                          String smiles, String filePath, String fileType) {}
    public record Artifact(String code, String taskType, String method, String filePath, String fileType, long sizeBytes,
                           String kind, String status, String related) {}
}
