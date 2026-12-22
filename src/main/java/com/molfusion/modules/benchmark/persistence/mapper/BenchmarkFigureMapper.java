package com.molfusion.modules.benchmark.persistence.mapper;

import com.molfusion.modules.benchmark.persistence.po.BenchmarkFigurePO;
import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * benchmark_figure 表的基础数据访问接口。
 *
 * @author MolFusion
 */
@Mapper
public interface BenchmarkFigureMapper extends BaseMapper<BenchmarkFigurePO> {
}
