package com.molfusion.modules.benchmark.query;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.molfusion.modules.benchmark.dto.BenchmarkQuery;
import com.molfusion.modules.benchmark.persistence.po.BenchmarkGeneratedMoleculePO;

/**
 * 历史产物列表的 MyBatis-Plus 查询参数：筛选条件、展示投影、主键排序与分页请求。
 * 进程内总数缓存与 VO 装配仍由 Service 编排。
 */
public final class BenchmarkProductQuery {
    private BenchmarkProductQuery() {}

    /** 总数只由筛选条件决定，页码与页大小不参与缓存键。 */
    public static BenchmarkQuery countKey(BenchmarkQuery query) {
        return new BenchmarkQuery(query.taskType(), query.method(), query.q(), null, null);
    }

    /** 统计与分页共用的筛选条件；关键词沿用 LOCATE 子串匹配，不把 %、_ 当作通配符。 */
    public static LambdaQueryWrapper<BenchmarkGeneratedMoleculePO> filter(BenchmarkQuery query) {
        var wrapper = new LambdaQueryWrapper<BenchmarkGeneratedMoleculePO>()
                .eq(BenchmarkGeneratedMoleculePO::getTaskType, query.taskType());
        if (!query.method().isEmpty()) wrapper.eq(BenchmarkGeneratedMoleculePO::getMethodName, query.method());
        if (!query.q().isEmpty()) {
            wrapper.apply("(LOCATE({0}, molecule_label) OR LOCATE({0}, method_name) "
                    + "OR LOCATE({0}, target_label) OR LOCATE({0}, smiles))", query.q());
        }
        return wrapper;
    }

    /** 当前页只读取展示字段并按主键升序，分页 SQL 交给 MyBatis-Plus 分页拦截器生成。 */
    public static LambdaQueryWrapper<BenchmarkGeneratedMoleculePO> pageFilter(BenchmarkQuery query) {
        return filter(query)
                .select(BenchmarkGeneratedMoleculePO::getGeneratedCode, BenchmarkGeneratedMoleculePO::getTaskType,
                        BenchmarkGeneratedMoleculePO::getMethodName, BenchmarkGeneratedMoleculePO::getTargetLabel,
                        BenchmarkGeneratedMoleculePO::getMoleculeLabel, BenchmarkGeneratedMoleculePO::getSmiles,
                        BenchmarkGeneratedMoleculePO::getFilePath, BenchmarkGeneratedMoleculePO::getFileType)
                .orderByAsc(BenchmarkGeneratedMoleculePO::getId);
    }

    /** 总数已由 Service 缓存单独统计，分页查询只取当前页，不再执行 COUNT。 */
    public static Page<BenchmarkGeneratedMoleculePO> pageRequest(BenchmarkQuery query) {
        return Page.of(query.page(), query.size(), false);
    }
}
