package com.molfusion.modules.export.domain;

/** 异步导出任务的生命周期状态。 */
public enum ExportStatus {
    PENDING,
    PROCESSING,
    DONE,
    FAILED,
    EXPIRED
}
