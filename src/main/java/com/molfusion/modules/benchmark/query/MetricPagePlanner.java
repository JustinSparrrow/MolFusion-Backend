package com.molfusion.modules.benchmark.query;

import com.molfusion.modules.benchmark.dto.BenchmarkQuery;
import com.molfusion.modules.benchmark.dto.MetricFilters;
import com.molfusion.modules.benchmark.persistence.mapper.BenchmarkModelMetricMapper.MetricRange;
import com.molfusion.modules.benchmark.persistence.mapper.BenchmarkModelMetricMapper.MetricsPageQuery.Criteria;
import com.molfusion.modules.benchmark.persistence.mapper.BenchmarkModelMetricMapper.MetricsPageQuery.Ordering;
import com.molfusion.modules.benchmark.persistence.mapper.BenchmarkModelMetricMapper.MetricsPageQuery.PageWindow;
import com.molfusion.modules.benchmark.persistence.mapper.BenchmarkModelMetricMapper.MetricsPageQuery;

/** 将请求筛选条件转换为数据库分页参数。靠近尾页时反向读取，输出顺序保持不变。 */
public final class MetricPagePlanner {
    private MetricPagePlanner() {}

    public static MetricsPageQuery plan(BenchmarkQuery query, MetricFilters filters, MetricRange range) {
        boolean ranked = filters.comparable();
        long remaining = Math.max(0, range.total() - query.offset());
        int limit = (int) Math.min(query.size(), remaining);
        boolean reverse = remaining - limit < query.offset();
        boolean outputAscending = !ranked || "asc".equals(filters.sort());
        // 组合索引不能直接排序时（方法/轮次仅一侧被过滤、关键词或靶点），避免误选全库单列数值索引，改为排序窄投影。
        boolean numericSort = ranked && (filters.runName().isEmpty() != query.method().isEmpty()
                || !query.q().isEmpty() || !filters.target().isEmpty());
        return new MetricsPageQuery(
                new Criteria(query.taskType(), query.method(), query.q(),
                        filters.scope(), filters.metricName(), filters.runName(), filters.target()),
                new PageWindow(reverse ? remaining - limit : query.offset(), limit,
                        range.firstId(), range.lastId(), range.methods(), range.runs(),
                        !range.methods().isEmpty() && !range.methods().contains(""),
                        !range.runs().isEmpty() && !range.runs().contains(""),
                        range.hasTargets()),
                new Ordering(ranked, numericSort, outputAscending != reverse, outputAscending));
    }
}
