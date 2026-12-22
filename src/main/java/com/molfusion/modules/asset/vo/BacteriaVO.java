package com.molfusion.modules.asset.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "细菌视图对象（与 bacteria 表业务字段对齐）")
@Data
public class BacteriaVO {

    @Schema(description = "数据库主键", example = "1")
    private Long id;

    private String molid;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    private String name;
    private String nameZh;
    private String alias;
    private String pathogenesis;
    private String symptoms;
    private String category;
    private String rawData;

    private Long relatedMoleculeCount;
    @Schema(description = "关联分子预览（精确搜索回填，最多12条）")
    private List<MoleculeVO> molecules;
}
