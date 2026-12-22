package com.molfusion.modules.asset.query;

import com.molfusion.modules.asset.api.MoleculeData;
import com.molfusion.modules.asset.persistence.po.MoleculePO;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

/** 数据库字段更名时在这里显式映射，缺失的目标字段会使编译失败。 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
interface MoleculeDataMapper {
    MoleculeData toData(MoleculePO row);
}
