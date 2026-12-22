package com.molfusion.modules.asset.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Schema(description = "全局模糊搜索结果，按实体类型分组")
@Data
public class GlobalSearchVO {

    @Schema(description = "命中的分子列表")
    private List<MoleculeVO> molecules = new ArrayList<>();

    @Schema(description = "命中的靶点列表")
    private List<TargetVO> targets = new ArrayList<>();

    @Schema(description = "命中的病毒列表")
    private List<VirusVO> viruses = new ArrayList<>();

    @Schema(description = "命中的细菌列表")
    private List<BacteriaVO> bacteria = new ArrayList<>();
}
