package com.molfusion.modules.export.worker;

import com.molfusion.modules.export.domain.ExportStatus;
import com.molfusion.modules.export.task.ExportTaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.export.recovery-enabled", matchIfMissing = true)
class ZipRecovery implements SmartInitializingSingleton {
    private final ExportTaskRepository tasks;
    private final MoleculeZipWorker worker;

    @Override
    public void afterSingletonsInstantiated() {
        int interrupted = tasks.requeueInterrupted();
        long cursor = 0;
        int submitted = 0;
        while (true) {
            var rows = tasks.pendingAfter(cursor);
            if (rows.isEmpty()) break;
            for (var row : rows) {
                var task = row.task();
                cursor = task.id();
                List<Long> ids;
                try {
                    ids = parseIds(row.batchIds());
                    if (!task.ticketId().matches("[0-9a-f]{32}")) throw new IllegalArgumentException();
                } catch (IllegalArgumentException invalid) {
                    task.fail("缺少有效的导出参数，请重新提交");
                    tasks.update(task, ExportStatus.PENDING);
                    continue;
                }
                worker.processAsyncZip(task.ticketId(), ids);
                submitted++;
            }
        }
        log.info("ZIP 重启恢复：中断 {}，提交 {}", interrupted, submitted);
    }

    static List<Long> parseIds(String input) {
        if (input == null || input.isBlank()) throw new IllegalArgumentException();
        String[] parts = input.split(",", -1);
        if (parts.length > 500) throw new IllegalArgumentException();
        var ids = Arrays.stream(parts).map(Long::valueOf).distinct().toList();
        if (ids.stream().anyMatch(id -> id <= 0)) throw new IllegalArgumentException();
        return ids;
    }
}
