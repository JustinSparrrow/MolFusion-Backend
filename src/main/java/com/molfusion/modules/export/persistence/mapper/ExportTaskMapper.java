package com.molfusion.modules.export.persistence.mapper;

import com.molfusion.modules.export.persistence.po.ExportTaskPO;
import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * export_task 表的基础数据访问接口。
 *
 * @author MolFusion
 */
@Mapper
public interface ExportTaskMapper extends BaseMapper<ExportTaskPO> {
}
