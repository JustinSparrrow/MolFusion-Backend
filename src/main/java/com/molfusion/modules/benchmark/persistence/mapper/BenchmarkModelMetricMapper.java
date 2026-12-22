package com.molfusion.modules.benchmark.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.molfusion.modules.benchmark.persistence.po.BenchmarkModelMetricPO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * benchmark_model_metric 表的数据访问接口。
 *
 * @author MolFusion
 */
@Mapper
public interface BenchmarkModelMetricMapper extends BaseMapper<BenchmarkModelMetricPO> {
    // 以下为生成基础 Mapper 后增加的只读统计查询；结果不是单表完整行。
    List<GroupRow> selectGroups();

    /** 按 {@link MetricsPageQuery} 定型的筛选、深页窗口与排序计划读取一页指标明细。 */
    List<BenchmarkModelMetricPO> selectMetricsPage(MetricsPageQuery query);

    /** 指标筛选后的聚合窗口：Catalog 从分组行汇总，只约束明细页边界，不携带明细。 */
    record MetricRange(long total, long firstId, long lastId, List<String> methods,
                       List<String> runs, boolean hasTargets) {
        public MetricRange {
            methods = List.copyOf(methods);
            runs = List.copyOf(runs);
        }
    }

    /** 由评测模块生成的分页参数，XML 根据这些标记选择固定的 SQL 分支。 */
    record MetricsPageQuery(Criteria criteria, PageWindow window, Ordering order) {
        public record Criteria(String taskType, String method, String q, String scope, String metricName,
                               String runName, String target) {}

        public record PageWindow(long offset, int limit, long firstId, long lastId,
                                 List<String> methods, List<String> runs,
                                 boolean includeMethods, boolean includeRuns, boolean hasTargets) {}

        public record Ordering(boolean ranked, boolean numericSort, boolean scanAscending, boolean outputAscending) {}

    }

    /** GROUP BY 聚合后的计数，列并不对应单表 PO。 */
    record GroupRow(String taskType, String methodName, String scope, String metricName, String runName,
                    String targetLabel, long entries, long numbers, double amount, long firstId, long lastId) {
    }
}
