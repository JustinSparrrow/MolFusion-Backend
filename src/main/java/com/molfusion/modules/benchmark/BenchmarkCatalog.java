package com.molfusion.modules.benchmark;

import com.molfusion.modules.benchmark.BenchmarkVO.*;
import com.molfusion.modules.benchmark.dto.BenchmarkQuery;
import com.molfusion.modules.benchmark.dto.MetricFilters;
import com.molfusion.modules.benchmark.persistence.mapper.BenchmarkModelMetricMapper.GroupRow;
import com.molfusion.modules.benchmark.persistence.mapper.BenchmarkModelMetricMapper.MetricRange;
import com.molfusion.modules.benchmark.persistence.po.BenchmarkFigurePO;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 只读内存视图：首次访问时由分组聚合、图表元数据与产物计数构建，之后只做筛选、分页、汇总与排名。
 * 不访问数据库或文件，也不缓存百万行指标明细或大文件内容。
 */
final class BenchmarkCatalog {
    public record Method(String taskType, String method) {}
    public record Selection(Options options, List<Rank> ranking, MetricRange range) {}

    private final List<GroupRow> groups;
    private final List<Figure> figures;
    private final Overview overview;

    public BenchmarkCatalog(List<GroupRow> groups, List<BenchmarkFigurePO> figureRows, Map<Method, Long> products) {
        this.groups = List.copyOf(groups);
        Map<Method, Long> metrics = groups.stream().collect(Collectors.groupingBy(
                g -> new Method(g.taskType(), g.methodName()), Collectors.summingLong(GroupRow::entries)));
        Set<Method> methods = new TreeSet<>(Comparator.comparing(Method::taskType).thenComparing(Method::method));
        methods.addAll(metrics.keySet());
        methods.addAll(products.keySet());

        // 离线脚本会把公共图的文件名推断为方法名。仅承认由指标或产物证实的同任务方法。
        this.figures = figureRows.stream().map(f -> new Figure(f.getFigureCode(), f.getTaskType(),
                        Objects.toString(f.getMethodName(), ""), Objects.toString(f.getFigureTitle(), ""),
                        Objects.toString(f.getMetricScope(), ""), f.getFilePath()))
                .map(f -> methods.contains(new Method(f.taskType(), f.method())) ? f
                        : new Figure(f.code(), f.taskType(), "", f.title(), f.scope(), f.filePath())).toList();
        List<Summary> summaries = methods.stream().filter(k -> !k.method().isEmpty()).map(k -> new Summary(
                k.taskType(), k.method(), metrics.getOrDefault(k, 0L),
                this.figures.stream().filter(f -> f.taskType().equals(k.taskType()) && f.method().equals(k.method())).count(),
                products.getOrDefault(k, 0L))).toList();
        Set<String> tasks = new TreeSet<>();
        methods.forEach(k -> tasks.add(k.taskType()));
        figureRows.forEach(f -> tasks.add(f.getTaskType()));
        List<TaskTotal> totals = tasks.stream().map(t -> new TaskTotal(t, count(metrics, t),
                figures.stream().filter(f -> f.taskType().equals(t)).count(), count(products, t))).toList();
        overview = new Overview(summaries, totals, options(groups, GroupRow::scope),
                options(groups, GroupRow::metricName));
    }

    private static long count(Map<Method, Long> counts, String task) {
        return counts.entrySet().stream().filter(e -> e.getKey().taskType().equals(task))
                .mapToLong(Map.Entry::getValue).sum();
    }

    public Overview overview() {
        return overview;
    }

    public Page<Figure> figures(BenchmarkQuery query) {
        List<Figure> matches = figures.stream().filter(f -> query.taskType().equals(f.taskType())
                && accepts(query.method(), f.method()) && contains(query.q(), f.title(), f.method())).toList();
        return new Page<>(matches.stream().skip(query.offset()).limit(query.size()).toList(),
                matches.size(), query.page(), query.size());
    }

    public Selection select(BenchmarkQuery query, MetricFilters filters) {
        // 逐级生成下拉框，不让下游选项或自由检索词锁死上游。
        List<GroupRow> byMethod = groups.stream().filter(g -> query.taskType().equals(g.taskType())
                && accepts(query.method(), g.methodName())).toList();
        List<GroupRow> byScope = byMethod.stream().filter(g -> accepts(filters.scope(), g.scope())).toList();
        List<GroupRow> byName = byScope.stream().filter(g -> accepts(filters.metricName(), g.metricName())).toList();
        List<GroupRow> byRun = byName.stream().filter(g -> accepts(filters.runName(), g.runName())).toList();
        Options options = new Options(options(byMethod, GroupRow::scope), options(byScope, GroupRow::metricName),
                options(byName, GroupRow::runName), options(byRun, GroupRow::targetLabel));
        List<GroupRow> matches = byRun.stream().filter(g -> accepts(filters.target(), g.targetLabel())
                && contains(query.q(), g.metricName(), g.methodName(), g.runName(), g.targetLabel())).toList();
        MetricRange range = new MetricRange(matches.stream().mapToLong(GroupRow::entries).sum(),
                matches.stream().mapToLong(GroupRow::firstId).min().orElse(0),
                matches.stream().mapToLong(GroupRow::lastId).max().orElse(0),
                matches.stream().map(GroupRow::methodName).distinct().toList(),
                matches.stream().map(GroupRow::runName).distinct().toList(), !options.targets().isEmpty());
        return new Selection(options, ranking(matches, filters), range);
    }

    private static List<Rank> ranking(List<GroupRow> matches, MetricFilters filters) {
        if (!filters.comparable() || "SUMMARY".equals(filters.scope())) return List.of();
        // 跨轮次合并总和及非空数，不对样本量不同的组直接求均值的均值。
        Map<String, List<GroupRow>> methods = matches.stream()
                .filter(g -> g.numbers() > 0 && !g.methodName().isEmpty())
                .collect(Collectors.groupingBy(GroupRow::methodName, TreeMap::new, Collectors.toList()));
        Comparator<Rank> order = Comparator.comparingDouble(Rank::average);
        if (filters.sort().equals("desc")) order = order.reversed();
        return methods.entrySet().stream().map(entry -> {
            long n = entry.getValue().stream().mapToLong(GroupRow::numbers).sum();
            double sum = entry.getValue().stream().mapToDouble(GroupRow::amount).sum();
            return new Rank(entry.getKey(), sum / n, n);
        }).sorted(order.thenComparing(Rank::method)).toList();
    }

    private static List<String> options(List<GroupRow> rows, Function<GroupRow, String> field) {
        return rows.stream().map(field).filter(s -> !s.isEmpty()).distinct().sorted().toList();
    }

    private static boolean accepts(String filter, String value) {
        return filter.isEmpty() || filter.equals(value);
    }

    private static boolean contains(String keyword, String... fields) {
        if (keyword.isEmpty()) return true;
        String term = keyword.toLowerCase(Locale.ROOT);
        for (String field : fields) {
            if (field.toLowerCase(Locale.ROOT).contains(term)) return true;
        }
        return false;
    }
}
