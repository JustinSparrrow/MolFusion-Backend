package com.molfusion.modules.export.domain;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 异步导出任务聚合。状态只能通过开始、完成、失败、清理过期等业务动作改变。
 * 数据库映射由 repository 包负责，本类不依赖 Spring、MyBatis 或 Web 模型。
 */
public final class ExportTask {
    private static final String TICKET_PATTERN = "[0-9a-f]{32}";
    private static final String DEFAULT_ERROR = "导出任务执行失败";

    private final Long id;
    private final String ticketId;
    private final ExportType exportType;
    private final LocalDateTime createTime;
    private final LocalDateTime updateTime;
    private ExportStatus status;
    private String fileUrl;
    private Long fileSize;
    private String errorMessage;
    private LocalDateTime expireTime;

    private ExportTask(Long id, String ticketId, ExportType exportType, ExportStatus status,
                       String fileUrl, Long fileSize, String errorMessage, LocalDateTime expireTime,
                       LocalDateTime createTime, LocalDateTime updateTime) {
        this.id = id;
        this.ticketId = Objects.requireNonNull(ticketId, "ticketId");
        this.exportType = Objects.requireNonNull(exportType, "exportType");
        this.status = Objects.requireNonNull(status, "status");
        this.fileUrl = fileUrl;
        this.fileSize = fileSize;
        this.errorMessage = errorMessage;
        this.expireTime = expireTime;
        this.createTime = createTime;
        this.updateTime = updateTime;
    }

    public static ExportTask createZip(String ticketId, LocalDateTime now, Duration retention) {
        if (ticketId == null || !ticketId.matches(TICKET_PATTERN)) {
            throw new IllegalArgumentException("导出票据必须是 32 位小写十六进制字符串");
        }
        Objects.requireNonNull(now, "now");
        requireRetention(retention);
        return new ExportTask(null, ticketId, ExportType.ZIP, ExportStatus.PENDING,
                null, null, null, now.plus(retention), now, now);
    }

    /** 仅供持久化层从数据库恢复完整状态。合法性仍由构造校验和后续状态转换约束。 */
    public static ExportTask restore(Long id, String ticketId, ExportType exportType, ExportStatus status,
                                     String fileUrl, Long fileSize, String errorMessage, LocalDateTime expireTime,
                                     LocalDateTime createTime, LocalDateTime updateTime) {
        if (ticketId == null || ticketId.isBlank()) throw new IllegalArgumentException("导出票据不能为空");
        return new ExportTask(id, ticketId, exportType, status, fileUrl, fileSize, errorMessage, expireTime,
                createTime, updateTime);
    }

    public void start(LocalDateTime now) {
        Objects.requireNonNull(now, "now");
        requireStatus(ExportStatus.PENDING, "开始处理");
        status = ExportStatus.PROCESSING;
        errorMessage = null;
    }

    public void complete(String fileUrl, long fileSize, LocalDateTime now, Duration retention) {
        requireStatus(ExportStatus.PROCESSING, "完成");
        Objects.requireNonNull(now, "now");
        if (fileUrl == null || fileUrl.isBlank()) throw new IllegalArgumentException("完成的任务必须具有下载地址");
        if (fileSize < 0) throw new IllegalArgumentException("导出文件大小不能为负数");
        requireRetention(retention);
        status = ExportStatus.DONE;
        this.fileUrl = fileUrl;
        this.fileSize = fileSize;
        errorMessage = null;
        expireTime = now.plus(retention);
    }

    public void fail(String reason) {
        if (status != ExportStatus.PENDING && status != ExportStatus.PROCESSING) {
            throw new IllegalStateException("只有待处理或处理中的任务可以标记失败，当前状态：" + status);
        }
        status = ExportStatus.FAILED;
        errorMessage = reason == null || reason.isBlank() ? DEFAULT_ERROR : reason;
        fileUrl = null;
        fileSize = null;
        expireTime = null;
    }

    /** 查询展示口径：已过期的 DONE 任务对外显示为 EXPIRED，但不改变数据库状态。 */
    public boolean isExpiredAt(LocalDateTime now) {
        Objects.requireNonNull(now, "now");
        return status == ExportStatus.DONE && expireTime != null && expireTime.isBefore(now);
    }

    /** 只有文件已成功删除且已达到过期时间的 DONE 任务，才能完成 EXPIRED 状态迁移。 */
    public void expireAfterCleanup(LocalDateTime now) {
        if (!isExpiredAt(now)) {
            throw new IllegalStateException("只有已到期的 DONE 任务可以清理为 EXPIRED，当前状态：" + status);
        }
        status = ExportStatus.EXPIRED;
        fileUrl = null;
    }

    private void requireStatus(ExportStatus expected, String action) {
        if (status != expected) {
            throw new IllegalStateException("任务不能" + action + "：期望 " + expected + "，当前 " + status);
        }
    }

    private static void requireRetention(Duration retention) {
        if (retention == null || retention.isZero() || retention.isNegative()) {
            throw new IllegalArgumentException("导出有效期必须大于零");
        }
    }

    public Long id() { return id; }
    public String ticketId() { return ticketId; }
    public ExportType exportType() { return exportType; }
    public ExportStatus status() { return status; }
    public String fileUrl() { return fileUrl; }
    public Long fileSize() { return fileSize; }
    public String errorMessage() { return errorMessage; }
    public LocalDateTime expireTime() { return expireTime; }
    public LocalDateTime createTime() { return createTime; }
    public LocalDateTime updateTime() { return updateTime; }
}
