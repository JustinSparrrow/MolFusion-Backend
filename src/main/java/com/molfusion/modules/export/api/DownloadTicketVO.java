package com.molfusion.modules.export.api;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "ZIP 异步导出任务状态")
@Data
public class DownloadTicketVO {

    @Schema(description = "32 位十六进制 ticket", example = "a1b2c3d4e5f6789012345678abcdef01")
    private String ticketId;

    @Schema(description = "任务状态", allowableValues = {"PENDING", "PROCESSING", "DONE", "FAILED", "EXPIRED"}, example = "DONE")
    private String status;

    @Schema(description = "下载 URL，DONE 且未过期时有效")
    private String fileUrl;

    @Schema(description = "文件大小（字节）")
    private Long fileSize;

    @Schema(description = "失败原因")
    private String errorMessage;

    @Schema(description = "下载链接过期时间")
    private LocalDateTime expireTime;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
