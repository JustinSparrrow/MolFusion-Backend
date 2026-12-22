package com.molfusion.modules.asset.api;

import java.util.List;

/** 导出模块可以使用的资产读取接口，不暴露 MyBatis 参数或表对象。 */
public interface MoleculeExportSource {
    /** 找不到指定分子时返回 null。 */
    MoleculeData findDetail(long id);

    /** 返回归档所需列，按主键升序排列；不存在的 ID 不出现在结果中。 */
    List<MoleculeData> findArchiveRows(List<Long> ids);
}
