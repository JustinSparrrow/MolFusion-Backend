package com.molfusion.modules.export.worker;

/** 归档已写入磁盘后的物理结果；有效期由 ExportTask 根据完成时间和保留策略计算。 */
record ZipExportResult(String fileUrl, long fileSize) {
}
