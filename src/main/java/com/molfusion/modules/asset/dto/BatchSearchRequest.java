package com.molfusion.modules.asset.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Schema(description = "批量查询请求体")
@Data
public class BatchSearchRequest {

    @Schema(description = "实体类型", allowableValues = {"MOLECULE", "TARGET", "VIRUS", "BACTERIA"}, example = "MOLECULE")
    @Pattern(regexp = "(?i)^(MOLECULE|TARGET|VIRUS|BACTERIA)$", message = "实体类型仅支持 MOLECULE、TARGET、VIRUS、BACTERIA")
    private String mainEntityType;

    @Schema(description = "批量查询主键 ID 列表，最多 500 个")
    @NotEmpty(message = "批量查询ID不能为空")
    @Size(max = 500, message = "单次批量查询不能超过500个ID")
    private List<@NotNull(message = "批量查询ID不能为空") @Positive(message = "批量查询ID必须为正数") Long> batchIds;
}
