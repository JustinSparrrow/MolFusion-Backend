package com.molfusion.modules.export;

import com.molfusion.common.exception.BusinessException;
import com.molfusion.common.result.ResultVO;
import com.molfusion.modules.export.api.DownloadTicketVO;
import com.molfusion.modules.export.api.ExportRequest;
import com.molfusion.modules.export.api.ExportResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Tag(name = "导出模块", description = "UC-3 Excel 即时导出与 ZIP 异步导出")
@RestController
@RequestMapping("/api/export")
@RequiredArgsConstructor
@Validated
class ExportController {

    private final ExportService exportService;

    @Operation(
            summary = "UC-3.1/3.2 创建导出任务",
            description = """
                    EXCEL：需提供 singleId，可同步返回文件流。
                    ZIP：需提供 batchIds，异步生成，返回 ticketId 供轮询。
                    """
    )
    @ApiResponse(responseCode = "200", description = "成功；ZIP 时 data 含 ticketId")
    @ApiResponse(responseCode = "400", description = "导出参数不合法", content = @Content)
    @PostMapping("/prepare")
    public ResultVO<?> prepareExport(@Valid @RequestBody ExportRequest dto, HttpServletResponse response) {
        ExportResult result = exportService.prepare(dto);
        if (result instanceof ExportResult.Ticket ticket) return ResultVO.success(ticket.value());

        ExportResult.Workbook workbook = (ExportResult.Workbook) result;
        String filename = URLEncoder.encode(workbook.filename(), StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + filename);
        try {
            workbook.writer().writeTo(response.getOutputStream());
        } catch (IOException | RuntimeException e) {
            if (!response.isCommitted()) response.reset();
            throw new BusinessException(500, "Excel 导出失败");
        }
        return null;
    }

    @Operation(summary = "UC-3.3 轮询导出任务状态", description = "过期任务返回 EXPIRED 并隐藏下载 URL，文件由定时任务清理。")
    @ApiResponse(responseCode = "200", description = "成功")
    @ApiResponse(responseCode = "404", description = "ticket 不存在", content = @Content)
    @GetMapping("/fetch/{ticketId}")
    public ResultVO<DownloadTicketVO> fetchTicketStatus(
            @Parameter(description = "32 位十六进制 ticket", example = "a1b2c3d4e5f6789012345678abcdef01")
            @PathVariable("ticketId") @Pattern(regexp = "^[a-fA-F0-9]{32}$", message = "下载凭证格式不正确") String ticketId) {
        return ResultVO.success(exportService.fetchTicketStatus(ticketId));
    }
}
