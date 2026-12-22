package com.molfusion.modules.export;

import com.molfusion.modules.export.api.DownloadTicketVO;
import com.molfusion.modules.export.api.ExportRequest;
import com.molfusion.modules.export.api.ExportResult;

interface ExportService {
    ExportResult prepare(ExportRequest request);
    DownloadTicketVO fetchTicketStatus(String ticketId);
}
