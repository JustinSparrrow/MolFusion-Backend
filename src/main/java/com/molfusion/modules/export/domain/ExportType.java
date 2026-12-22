package com.molfusion.modules.export.domain;

/** 持久化导出任务使用的格式；Excel 为同步输出，不创建任务记录。 */
public enum ExportType {
    EXCEL,
    ZIP
}
