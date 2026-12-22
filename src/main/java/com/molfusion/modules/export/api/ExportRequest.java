package com.molfusion.modules.export.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Schema(description = "导出任务请求体")
@Data
public class ExportRequest {

    @Schema(description = "导出格式", allowableValues = {"EXCEL", "ZIP"}, example = "ZIP", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "导出类型不能为空")
    @Pattern(regexp = "(?i)^(EXCEL|ZIP)$", message = "导出类型仅支持 EXCEL 或 ZIP")
    private String exportType;

    @Schema(description = "资产类型（当前版本仅实现 MOLECULE 导出，其他值将被拒绝）", allowableValues = {"MOLECULE"}, example = "MOLECULE")
    @Pattern(regexp = "(?i)^(MOLECULE)?$", message = "当前版本仅支持 MOLECULE 导出")
    private String assetType;

    @Schema(description = "单实体 Excel 导出时的主键 ID")
    @Positive(message = "单实体ID必须为正数")
    private Long singleId;

    @Schema(description = "ZIP 批量导出时的主键 ID 列表")
    @Size(max = 500, message = "单次批量导出不能超过500个ID")
    private List<@NotNull @Positive(message = "批量导出ID必须为正数") Long> batchIds;

    @AssertTrue(message = "Excel导出必须提供单实体ID")
    public boolean isExcelExportValid() {
        return exportType == null || !"EXCEL".equalsIgnoreCase(exportType) || singleId != null;
    }

    @AssertTrue(message = "ZIP导出必须提供批量ID列表")
    public boolean isZipExportValid() {
        return exportType == null
                || !"ZIP".equalsIgnoreCase(exportType)
                || (batchIds != null && !batchIds.isEmpty());
    }
}
