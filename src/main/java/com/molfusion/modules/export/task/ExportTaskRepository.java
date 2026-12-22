package com.molfusion.modules.export.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.molfusion.modules.export.domain.ExportStatus;
import com.molfusion.modules.export.domain.ExportTask;
import com.molfusion.modules.export.domain.ExportType;
import com.molfusion.modules.export.persistence.mapper.ExportTaskMapper;
import com.molfusion.modules.export.persistence.po.ExportTaskPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** 导出任务的持久化适配层：隔离 MyBatis-Plus 实体与领域对象，不包含状态规则。 */
@Repository
@RequiredArgsConstructor
public class ExportTaskRepository {
    private final ExportTaskMapper mapper;

    public void insert(ExportTask task, List<Long> ids) {
        if (task.id() != null) throw new IllegalArgumentException("新任务不应包含数据库主键");
        ExportTaskPO row = toPO(task);
        row.setBatchIds(ids.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")));
        if (mapper.insert(row) != 1) throw new IllegalStateException("保存导出任务失败");
    }

    /** 单实例启动阶段执行，旧进程已退出，新请求尚未进入。 */
    public int requeueInterrupted() {
        return mapper.update(null, new LambdaUpdateWrapper<ExportTaskPO>()
                .eq(ExportTaskPO::getExportType, ExportType.ZIP.name())
                .eq(ExportTaskPO::getStatus, ExportStatus.PROCESSING.name())
                .set(ExportTaskPO::getStatus, ExportStatus.PENDING.name()));
    }

    public record PendingZip(ExportTask task, String batchIds) {}

    public List<PendingZip> pendingAfter(long id) {
        return mapper.selectList(new LambdaQueryWrapper<ExportTaskPO>()
                        .eq(ExportTaskPO::getExportType, ExportType.ZIP.name())
                        .eq(ExportTaskPO::getStatus, ExportStatus.PENDING.name())
                        .gt(ExportTaskPO::getId, id).orderByAsc(ExportTaskPO::getId).last("LIMIT 100"))
                .stream().map(row -> new PendingZip(toDomain(row), row.getBatchIds())).toList();
    }

    public void update(ExportTask task, ExportStatus expected) {
        if (task.id() == null) throw new IllegalArgumentException("未持久化的任务不能更新");
        // 使用显式 set，保证 FAILED/EXPIRED 所需的 null 字段能覆盖数据库原值。
        int changed = mapper.update(null, new LambdaUpdateWrapper<ExportTaskPO>()
                .eq(ExportTaskPO::getId, task.id())
                .eq(ExportTaskPO::getStatus, expected.name())
                .set(ExportTaskPO::getStatus, task.status().name())
                .set(ExportTaskPO::getFileUrl, task.fileUrl())
                .set(ExportTaskPO::getFileSize, task.fileSize())
                .set(ExportTaskPO::getErrorMessage, task.errorMessage())
                .set(ExportTaskPO::getExpireTime, task.expireTime()));
        if (changed != 1) throw new IllegalStateException("导出任务不存在或更新失败: " + task.ticketId());
    }

    public Optional<ExportTask> findByTicketId(String ticketId) {
        ExportTaskPO row = mapper.selectOne(new LambdaQueryWrapper<ExportTaskPO>()
                .eq(ExportTaskPO::getTicketId, ticketId));
        return Optional.ofNullable(row).map(ExportTaskRepository::toDomain);
    }

    public List<ExportTask> findExpiredDone(LocalDateTime now) {
        return mapper.selectList(new LambdaQueryWrapper<ExportTaskPO>()
                        .eq(ExportTaskPO::getStatus, ExportStatus.DONE.name())
                        .isNotNull(ExportTaskPO::getExpireTime).lt(ExportTaskPO::getExpireTime, now))
                .stream().map(ExportTaskRepository::toDomain).toList();
    }

    private static ExportTask toDomain(ExportTaskPO po) {
        return ExportTask.restore(po.getId(), po.getTicketId(), ExportType.valueOf(po.getExportType()),
                ExportStatus.valueOf(po.getStatus()), po.getFileUrl(), po.getFileSize(), po.getErrorMessage(),
                po.getExpireTime(), po.getCreateTime(), po.getUpdateTime());
    }

    private static ExportTaskPO toPO(ExportTask task) {
        ExportTaskPO po = new ExportTaskPO();
        po.setId(task.id());
        po.setTicketId(task.ticketId());
        po.setExportType(task.exportType().name());
        po.setStatus(task.status().name());
        po.setFileUrl(task.fileUrl());
        po.setFileSize(task.fileSize());
        po.setErrorMessage(task.errorMessage());
        po.setExpireTime(task.expireTime());
        po.setCreateTime(task.createTime());
        po.setUpdateTime(task.updateTime());
        return po;
    }
}
