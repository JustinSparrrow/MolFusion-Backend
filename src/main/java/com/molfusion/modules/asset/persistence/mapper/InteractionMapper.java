package com.molfusion.modules.asset.persistence.mapper;

import com.molfusion.modules.asset.persistence.po.InteractionPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import java.util.List;

/**
 * interaction 表的基础数据访问接口。
 *
 * @author MolFusion
 */
@Mapper
public interface InteractionMapper extends BaseMapper<InteractionPO> {
    record Preview(String ownerId, String moleculeId, long total) {}

    /** 去重后按关联分子编号取每个主体的前 12 条预览，SQL 见 InteractionMapper.xml。 */
    List<Preview> previews(@Param("type") String type, @Param("ids") List<String> ids);
}
