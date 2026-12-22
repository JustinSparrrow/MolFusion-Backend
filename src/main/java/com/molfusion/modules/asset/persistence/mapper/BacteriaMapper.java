package com.molfusion.modules.asset.persistence.mapper;

import com.molfusion.modules.asset.persistence.po.BacteriaPO;
import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * bacteria 表的基础数据访问接口。
 *
 * @author MolFusion
 */
@Mapper
public interface BacteriaMapper extends BaseMapper<BacteriaPO> {
}
