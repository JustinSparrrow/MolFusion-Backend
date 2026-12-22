package com.molfusion.modules.export.worker;

import com.molfusion.modules.export.domain.ExportStatus;
import com.molfusion.modules.export.domain.ExportTask;
import com.molfusion.modules.export.task.ExportTaskRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/** 异步归档任务模板：加载聚合、调用领域动作，再通过仓储保存，不直接拼状态更新 SQL。 */
@Slf4j
@Component
abstract class BaseZipWorker<T> {
    protected final ExportTaskRepository tasks;
    protected final Duration retention;

    protected BaseZipWorker(ExportTaskRepository tasks, Duration retention) {
        this.tasks = tasks;
        this.retention = retention;
    }

    @Async("exportThreadPool")
    public void processAsyncZip(String ticketId, List<Long> entityIds) {
        ExportTask task;
        try {
            task = tasks.findByTicketId(ticketId)
                    .orElseThrow(() -> new IllegalArgumentException("找不到导出任务: " + ticketId));
        } catch (Exception e) {
            log.error("无法加载导出任务 {}", ticketId, e);
            return;
        }
        try {
            task.start(LocalDateTime.now());
        } catch (IllegalStateException invalidState) {
            log.warn("导出任务 {} 当前状态不允许开始处理: {}", ticketId, invalidState.getMessage());
            return;
        }

        try {
            tasks.update(task, ExportStatus.PENDING);
        } catch (RuntimeException failure) {
            // 未确认取得执行权时不能覆盖其他工作器的状态。
            log.error("无法确认导出任务已领取: {}", ticketId, failure);
            return;
        }

        ZipExportResult result;
        try {
            result = writeArchive(ticketId, fetchEntityData(entityIds));
            task.complete(result.fileUrl(), result.fileSize(), LocalDateTime.now(), retention);
        } catch (Exception failure) {
            logFailure(ticketId, failure);
            if (saveFailure(task, failure)) discardArchive(ticketId);
            return;
        }
        try {
            tasks.update(task, ExportStatus.PROCESSING);
        } catch (RuntimeException failure) {
            reconcileCompletion(ticketId, result, failure);
        }
    }

    // 写入异常可能发生在提交之后。只对仍在处理的记录重试一次，不重新生成文件。
    private void reconcileCompletion(String ticketId, ZipExportResult result, RuntimeException failure) {
        log.warn("导出结果写入未确认，重新读取任务 {}", ticketId, failure);
        try {
            ExportTask stored = tasks.findByTicketId(ticketId).orElseThrow();
            if (stored.status() != ExportStatus.PROCESSING) return;
            stored.complete(result.fileUrl(), result.fileSize(), LocalDateTime.now(), retention);
            try {
                tasks.update(stored, ExportStatus.PROCESSING);
            } catch (RuntimeException retryFailure) {
                ExportTask latest = tasks.findByTicketId(ticketId).orElseThrow();
                if (latest.status() == ExportStatus.PROCESSING) {
                    if (saveFailure(latest, retryFailure)) discardArchive(ticketId);
                }
            }
        } catch (RuntimeException readFailure) {
            log.error("无法核对导出结果，需检查任务 {}", ticketId, readFailure);
        }
    }

    private boolean saveFailure(ExportTask task, Exception failure) {
        try {
            task.fail(failure.getMessage());
            tasks.update(task, ExportStatus.PROCESSING);
            return true;
        } catch (RuntimeException stateFailure) {
            log.error("导出任务 {} 无法保存 FAILED 状态", task.ticketId(), stateFailure);
            return false;
        }
    }

    private void logFailure(String ticketId, Exception e) {
        Throwable root = e;
        while (root.getCause() != null) root = root.getCause();
        if (root instanceof IllegalArgumentException) {
            log.warn("任务 {} 打包失败: {}", ticketId, e.getMessage());
        } else {
            log.error("任务 {} 打包失败", ticketId, e);
        }
    }

    protected abstract void discardArchive(String ticketId);
    protected abstract List<T> fetchEntityData(List<Long> entityIds);

    protected abstract ZipExportResult writeArchive(String ticketId, List<T> rawData);
}
