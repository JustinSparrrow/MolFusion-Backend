package com.molfusion.modules.export.worker;

import com.molfusion.modules.export.domain.ExportStatus;
import com.molfusion.modules.export.domain.ExportTask;
import com.molfusion.modules.export.task.ExportTaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.export.cleanup-enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class ExportCleanupWorker {

    private final ExportTaskRepository tasks;

    @Value("${app.export.storage-dir}")
    private String exportStorageDir;

    @Scheduled(
            initialDelayString = "${app.export.cleanup-initial-delay-ms:60000}",
            fixedDelayString = "${app.export.cleanup-fixed-delay-ms:3600000}"
    )
    public void cleanupExpiredExports() {
        LocalDateTime now = LocalDateTime.now();
        List<ExportTask> expiredTasks = tasks.findExpiredDone(now);

        for (ExportTask task : expiredTasks) {
            if (!deleteZipFile(task.ticketId())) {
                continue; // 保留 DONE，下一轮重试。
            }
            try {
                task.expireAfterCleanup(now);
                tasks.update(task, ExportStatus.DONE);
            } catch (RuntimeException failure) {
                log.error("保存过期状态失败，下次重新核对: {}", task.ticketId(), failure);
                continue;
            }
            log.info("导出任务已过期并清理: ticketId={}", task.ticketId());
        }
    }

    private boolean deleteZipFile(String ticketId) {
        if (ticketId == null || !ticketId.matches("[0-9a-fA-F]{32}")) {
            return false;
        }
        try {
            Path zipPath = Path.of(exportStorageDir).resolve(ticketId + ".zip").toAbsolutePath().normalize();
            Files.deleteIfExists(zipPath);
            return true; // 文件原本就不存在时也可以完成清理。
        } catch (Exception e) {
            log.warn("删除过期导出文件失败: ticketId={}, error={}", ticketId, e.getMessage());
            return false;
        }
    }
}
