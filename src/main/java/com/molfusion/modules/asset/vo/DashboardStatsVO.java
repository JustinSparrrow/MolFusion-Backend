package com.molfusion.modules.asset.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Map;

@Schema(description = "数据大盘统计")
@Data
public class DashboardStatsVO {

    @Schema(description = "分子总数")
    private Long totalMolecules;

    @Schema(description = "靶点总数")
    private Long totalTargets;

    @Schema(description = "病毒总数")
    private Long totalViruses;

    @Schema(description = "细菌总数")
    private Long totalBacteria;

    @Schema(description = "分子量区间分布，供图表渲染")
    private Map<String, Long> mwDistribution;
}
