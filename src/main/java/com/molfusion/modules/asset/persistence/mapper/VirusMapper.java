package com.molfusion.modules.asset.persistence.mapper;

import com.molfusion.modules.asset.persistence.po.VirusPO;
import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * virus 表的基础数据访问接口。
 *
 * @author MolFusion
 */
@Mapper
public interface VirusMapper extends BaseMapper<VirusPO> {
}
