package com.molfusion.modules.asset.search;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.molfusion.common.exception.BusinessException;
import com.molfusion.common.result.ResultVO;
import com.molfusion.modules.asset.dto.BatchSearchRequest;
import com.molfusion.modules.asset.dto.PreciseSearchRequest;
import com.molfusion.modules.asset.vo.GlobalSearchVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "搜索模块", description = "UC-1 全局模糊搜索、精确生态搜索、批量查询")
@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
@Validated
class SearchController {

    private final SearchService searchService;

    @Operation(
            summary = "UC-1.1 全局模糊搜索",
            description = "根据关键词并发检索分子、靶点、病毒、细菌，命中 InChIKey/UniProt 时使用启发式路由。"
    )
    @ApiResponse(responseCode = "200", description = "成功，返回分实体类型的候选列表")
    @ApiResponse(responseCode = "400", description = "参数校验失败", content = @Content)
    @ApiResponse(responseCode = "429", description = "请求过于频繁", content = @Content)
    @GetMapping("/fuzzy")
    public ResultVO<GlobalSearchVO> fuzzySearch(
            @Parameter(description = "搜索关键词，支持 molid、SMILES、InChIKey、UniProt 等")
            @RequestParam("keyword") @NotBlank(message = "关键词不能为空") @Size(max = 100, message = "关键词长度不能超过100个字符") String keyword) {
        if (!StringUtils.hasText(keyword)) {
            throw new BusinessException(400, "关键词不能为空");
        }
        return ResultVO.success(searchService.fuzzyGlobalSearch(keyword));
    }

    @Operation(
            summary = "UC-1.2 精确生态搜索",
            description = """
                    以 MOLECULE / TARGET / VIRUS / BACTERIA 为主体分页查询，并回填关联实体。
                    支持分子量区间、InChIKey、ChEMBL、PubChem 等过滤条件。
                    """
    )
    @ApiResponse(responseCode = "200", description = "成功，data 为 MyBatis-Plus 分页对象")
    @PostMapping("/precise")
    public ResultVO<Page<?>> preciseSearch(@Valid @RequestBody PreciseSearchRequest query) {
        return ResultVO.success(searchService.preciseSearch(query));
    }

    @Operation(
            summary = "UC-1.3 批量查询",
            description = "按主键 ID 列表批量拉取实体，返回 matchedList 与 unmatchedIds。"
    )
    @ApiResponse(responseCode = "200", description = "成功")
    @PostMapping("/batch")
    public ResultVO<Map<String, Object>> batchSearch(@Valid @RequestBody BatchSearchRequest query) {
        return ResultVO.success(searchService.batchSearch(query));
    }
}
