package com.molfusion.modules.asset.persistence.mapper;

import com.molfusion.modules.asset.persistence.po.MoleculePO;
import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import java.util.List;

/**
 * molecule 表的基础数据访问接口。
 *
 * @author MolFusion
 */
@Mapper
public interface MoleculeMapper extends BaseMapper<MoleculePO> {
    // 以下为生成基础 Mapper 后增加的大盘统计查询；聚合行不是单表完整实体。
    List<MwRangeCount> selectMwRangeCounts();

    /** 分子量区间聚合计数；区间标签与边界口径由 SQL 固定，列不对应单表 PO。 */
    record MwRangeCount(String range, long count) {
    }
}
