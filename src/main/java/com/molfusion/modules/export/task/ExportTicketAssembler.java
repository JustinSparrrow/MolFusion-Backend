package com.molfusion.modules.export.task;

import com.molfusion.modules.export.api.DownloadTicketVO;
import com.molfusion.modules.export.domain.ExportTask;

import java.time.LocalDateTime;

/** 将导出任务领域状态映射为 API 返回模型；过期只影响展示，不等于清理完成。 */
public final class ExportTicketAssembler {
    private ExportTicketAssembler() {
    }

    public static DownloadTicketVO toVO(ExportTask task, LocalDateTime now) {
        boolean expired = task.isExpiredAt(now);
        DownloadTicketVO ticket = new DownloadTicketVO();
        ticket.setTicketId(task.ticketId());
        ticket.setStatus(expired ? "EXPIRED" : task.status().name());
        ticket.setFileUrl(expired ? null : task.fileUrl());
        ticket.setFileSize(task.fileSize());
        ticket.setErrorMessage(task.errorMessage());
        ticket.setExpireTime(task.expireTime());
        ticket.setCreateTime(task.createTime());
        ticket.setUpdateTime(task.updateTime());
        return ticket;
    }
}
