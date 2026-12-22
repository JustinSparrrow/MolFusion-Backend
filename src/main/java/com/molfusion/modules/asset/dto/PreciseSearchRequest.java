package com.molfusion.modules.asset.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "精确生态搜索请求体")
@Data
public class PreciseSearchRequest {

    @Schema(description = "当前实体类型的数据库主键，详情页使用")
    @Positive
    private Long entityId;

    @Schema(description = "模糊/精确搜索关键词")
    @Size(max = 100, message = "关键词长度不能超过100个字符")
    private String keyword;

    @Schema(description = "页码，从 1 开始", example = "1", minimum = "1")
    @NotNull
    @Min(value = 1, message = "页码必须大于等于1")
    private Integer pageNum = 1;

    @Schema(description = "每页条数", example = "10", minimum = "1", maximum = "100")
    @NotNull
    @Min(value = 1, message = "每页数量必须大于等于1")
    @Max(value = 100, message = "每页数量不能超过100")
    private Integer pageSize = 10;

    @Schema(description = "Standard InChIKey")
    @Size(max = 64, message = "InChIKey长度不能超过64个字符")
    private String inchiKey;

    @Schema(description = "ChEMBL ID")
    @Size(max = 50, message = "ChEMBL ID长度不能超过50个字符")
    private String chemblId;

    @Schema(description = "PubChem CID")
    @Size(max = 50, message = "PubChem ID长度不能超过50个字符")
    private String pubchemId;

    @Schema(description = "最小分子量")
    @Positive(message = "最小分子量必须为正数")
    private Double minMw;

    @Schema(description = "最大分子量")
    @Positive(message = "最大分子量必须为正数")
    private Double maxMw;

    @Schema(description = "LogP 下界（含，允许负数）")
    private Double minLogP;

    @Schema(description = "LogP 上界（含，允许负数）")
    private Double maxLogP;

    @Schema(description = "主体实体类型", allowableValues = {"MOLECULE", "TARGET", "VIRUS", "BACTERIA"}, example = "MOLECULE")
    @Pattern(regexp = "(?i)^(MOLECULE|TARGET|VIRUS|BACTERIA)$", message = "主体实体类型仅支持 MOLECULE、TARGET、VIRUS、BACTERIA")
    private String mainEntityType;

    @Schema(description = "名称关键词（靶点/病毒/细菌精确搜索；分子搜索匹配 label 字段）")
    @Size(max = 100, message = "名称长度不能超过100个字符")
    private String name;

    @Schema(description = "外部 ID，如 UniProt ID")
    @Size(max = 100, message = "外部ID长度不能超过100个字符")
    private String externalId;

    @AssertTrue(message = "最小分子量不能大于最大分子量")
    public boolean isMolecularWeightRangeValid() {
        return minMw == null || maxMw == null || minMw <= maxMw;
    }

    @AssertTrue(message = "LogP 必须是有限数值，且下界不能大于上界")
    public boolean isLogPRangeValid() {
        return (minLogP == null || Double.isFinite(minLogP)) && (maxLogP == null || Double.isFinite(maxLogP))
                && (minLogP == null || maxLogP == null || minLogP <= maxLogP);
    }
}
