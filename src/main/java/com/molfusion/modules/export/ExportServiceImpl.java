package com.molfusion.modules.export;

import com.molfusion.common.exception.BusinessException;
import com.molfusion.modules.export.api.DownloadTicketVO;
import com.molfusion.modules.export.api.ExportRequest;
import com.molfusion.modules.export.api.ExportResult;
import com.molfusion.modules.export.domain.ExportTask;
import com.molfusion.modules.export.strategy.ExportStrategyFactory;
import com.molfusion.modules.export.task.ExportTaskRepository;
import com.molfusion.modules.export.task.ExportTicketAssembler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
class ExportServiceImpl implements ExportService {
    private final ExportStrategyFactory strategies;
    private final ExportTaskRepository tasks;

    @Override
    public ExportResult prepare(ExportRequest request) {
        return strategies.getStrategy(request.getExportType()).execute(request);
    }

    @Override
    public DownloadTicketVO fetchTicketStatus(String ticketId) {
        ExportTask task = tasks.findByTicketId(ticketId)
                .orElseThrow(() -> new BusinessException(404, "无效的下载凭证"));
        return ExportTicketAssembler.toVO(task, LocalDateTime.now());
    }
}
