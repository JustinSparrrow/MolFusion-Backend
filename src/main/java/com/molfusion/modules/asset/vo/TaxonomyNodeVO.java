package com.molfusion.modules.asset.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Schema(description = "病原体分类树节点")
@Data
public class TaxonomyNodeVO {

    @Schema(description = "节点唯一标识")
    private String id;

    @Schema(description = "叶节点对应实体的数据库主键，用于按类型查询详情")
    private Long entityId;

    @Schema(description = "显示名称", example = "病毒")
    private String label;

    @Schema(description = "是否为叶子节点")
    private Boolean isLeaf;

    @Schema(description = "子节点")
    private List<TaxonomyNodeVO> children = new ArrayList<>();
}
