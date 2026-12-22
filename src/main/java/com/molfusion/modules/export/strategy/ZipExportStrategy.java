package com.molfusion.modules.export.strategy;

import com.molfusion.common.exception.BusinessException;
import com.molfusion.modules.export.api.ExportRequest;
import com.molfusion.modules.export.api.ExportResult;
import com.molfusion.modules.export.domain.ExportTask;
import com.molfusion.modules.export.task.ExportTaskRepository;
import com.molfusion.modules.export.task.ExportTicketAssembler;
import com.molfusion.modules.export.worker.MoleculeZipWorker;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

@Service("zipExportStrategy")
class ZipExportStrategy implements ExportStrategy {
    private final ExportTaskRepository tasks;
    private final MoleculeZipWorker moleculeZipWorker;
    private final long expireHours;

    public ZipExportStrategy(ExportTaskRepository tasks, MoleculeZipWorker moleculeZipWorker,
                             @Value("${app.export.expire-hours:24}") long expireHours) {
        this.tasks = tasks;
        this.moleculeZipWorker = moleculeZipWorker;
        this.expireHours = expireHours;
    }

    @Override
    public ExportResult.Ticket execute(ExportRequest request) {
        if (request.getBatchIds() == null || request.getBatchIds().isEmpty()) {
            throw new BusinessException(400, "批量导出必须提供 ID 列表");
        }

        String ticketId = UUID.randomUUID().toString().replace("-", "");
        LocalDateTime now = LocalDateTime.now();
        ExportTask task = ExportTask.createZip(ticketId, now, Duration.ofHours(expireHours));
        var ids = request.getBatchIds().stream().distinct().toList();
        tasks.insert(task, ids);
        // 票据落库后再提交给后台线程，保证 Worker 能按票据加载任务。
        moleculeZipWorker.processAsyncZip(ticketId, ids);
        return new ExportResult.Ticket(ExportTicketAssembler.toVO(task, now));
    }
}
