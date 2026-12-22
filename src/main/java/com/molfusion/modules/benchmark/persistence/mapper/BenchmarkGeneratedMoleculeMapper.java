package com.molfusion.modules.benchmark.persistence.mapper;

import com.molfusion.modules.benchmark.persistence.po.BenchmarkGeneratedMoleculePO;
import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import java.util.List;

/**
 * benchmark_generated_molecule 表的基础数据访问接口。
 *
 * @author MolFusion
 */
@Mapper
public interface BenchmarkGeneratedMoleculeMapper extends BaseMapper<BenchmarkGeneratedMoleculePO> {
    // 生成基础 Mapper 后增加的统计查询，COUNT/GROUP BY 的结果不能映射成完整的单表实体。
    List<ProductCount> selectProductCounts();

    record ProductCount(String taskType, String methodName, long entries) {
    }
}
