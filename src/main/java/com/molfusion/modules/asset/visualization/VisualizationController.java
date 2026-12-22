package com.molfusion.modules.asset.visualization;

import com.molfusion.common.exception.BusinessException;
import com.molfusion.common.result.ResultVO;
import com.molfusion.modules.asset.vo.DashboardStatsVO;
import com.molfusion.modules.asset.vo.TaxonomyNodeVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;

@Tag(name = "可视化模块", description = "UC-2 数据大盘、分类树、3D 结构流")
@RestController
@RequestMapping("/api/visualization")
@RequiredArgsConstructor
@Validated
class VisualizationController {

    private final VisualizationService visualizationService;

    @Operation(summary = "UC-2.1 数据大盘统计", description = "返回分子/靶点/病毒/细菌总量及分子量分布，结果由 Redis 缓存。")
    @ApiResponse(responseCode = "200", description = "成功")
    @GetMapping("/dashboard/stats")
    public ResultVO<DashboardStatsVO> getDashboardStats() {
        return ResultVO.success(visualizationService.getDashboardStats());
    }

    @Operation(summary = "UC-2.2 病原体分类树", description = "返回病毒与细菌的层级导航树节点。")
    @ApiResponse(responseCode = "200", description = "成功")
    @GetMapping("/taxonomy/tree")
    public ResultVO<List<TaxonomyNodeVO>> getTaxonomyTree() {
        return ResultVO.success(visualizationService.getTaxonomyTree());
    }

    @Operation(
            summary = "UC-2.3 3D 结构流式下载",
            description = """
                    直接写入 HTTP 响应流（非 JSON ResultVO）。
                    Content-Type 为 chemical/x-mdl-sdfile 或 application/octet-stream。
                    受 URL 白名单、超时与最大文件大小限制。
                    """
    )
    @ApiResponse(responseCode = "200", description = "SDF 二进制流", content = @Content(mediaType = "application/octet-stream"))
    @ApiResponse(responseCode = "400", description = "分子 ID 无效", content = @Content)
    @ApiResponse(responseCode = "404", description = "分子或 3D 文件不存在", content = @Content)
    @GetMapping("/molecule/{id}/3d-model")
    public void get3DModelStream(
            @Parameter(description = "分子主键 ID")
            @PathVariable("id") @Positive(message = "分子ID必须为正数") Long moleculeId,
            HttpServletResponse response) throws IOException {
        if (moleculeId == null || moleculeId <= 0) {
            throw new BusinessException(400, "分子ID必须为正数");
        }
        response.setContentType("application/octet-stream");
        response.setHeader("Content-Disposition", "attachment; filename=" + moleculeId + "_model.sdf");
        try {
            visualizationService.stream3DModel(moleculeId, response.getOutputStream());
        } catch (BusinessException ex) {
            if (!response.isCommitted()) response.reset();
            throw ex;
        }
    }
}
