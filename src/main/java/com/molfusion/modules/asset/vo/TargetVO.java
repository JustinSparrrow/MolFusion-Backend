package com.molfusion.modules.asset.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "靶点/蛋白质视图对象（与 target 表业务字段对齐）")
@Data
public class TargetVO {

    @Schema(description = "数据库主键", example = "1")
    private Long id;

    private String molid;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    private String name;
    private String uniprotId;

    @Schema(description = "3D 结构文件 URL（已前缀 app.media-base-url）")
    private String structure3d;

    private String virusMolid;
    private String sourceDb;
    private String rawData;

    private Long relatedMoleculeCount;
    @Schema(description = "关联分子预览（精确搜索回填，最多12条）")
    private List<MoleculeVO> molecules;
}
