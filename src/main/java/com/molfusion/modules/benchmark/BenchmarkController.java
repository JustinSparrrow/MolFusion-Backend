package com.molfusion.modules.benchmark;

import com.molfusion.common.result.ResultVO;
import com.molfusion.modules.benchmark.BenchmarkVO.*;
import com.molfusion.modules.benchmark.dto.ArtifactFilters;
import com.molfusion.modules.benchmark.dto.BenchmarkQuery;
import com.molfusion.modules.benchmark.dto.MetricFilters;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/benchmark")
@RequiredArgsConstructor
@Tag(name = "Benchmark", description = "检索已入库的历史复现结果，不启动实验")
class BenchmarkController {
    private final BenchmarkService service;

    @Operation(summary = "方法和任务汇总；公共图表仅计入任务总量")
    @GetMapping("/overview")
    public ResultVO<Overview> overview() {
        return ResultVO.success(service.overview());
    }

    @Operation(summary = "原始指标和方法排行榜", description = "限定任务、范围及指标名后，按筛选后所有数值记录计算各方法均值和记录数。"
            + "非数值不参与排名；asc 升序，默认 desc 降序。离线整理重复文件，异构历史汇总不参与排名，排名不受分页影响。")
    @GetMapping("/metrics")
    public ResultVO<MetricPage> metrics(@Valid @ParameterObject @ModelAttribute BenchmarkQuery query,
                                        @Valid @ParameterObject @ModelAttribute MetricFilters filters) {
        return ResultVO.success(service.metrics(query, filters));
    }

    @Operation(summary = "原始图表；公共图表的 method 为空串")
    @GetMapping("/figures")
    public ResultVO<Page<Figure>> figures(@Valid @ParameterObject @ModelAttribute BenchmarkQuery query) {
        return ResultVO.success(service.figures(query));
    }

    @Operation(summary = "历史产物条目（CSV 行或 SDF 文件，不代表独立分子数）")
    @GetMapping("/products")
    public ResultVO<Page<Product>> products(@Valid @ParameterObject @ModelAttribute BenchmarkQuery query) {
        return ResultVO.success(service.products(query));
    }

    @Operation(summary = "归档文件、指标来源和实验报告", description = "按方法名或相对路径检索文件清单。文件数与入库产物条目数独立。")
    @GetMapping("/artifacts")
    public ResultVO<Page<Artifact>> artifacts(@Valid @ParameterObject @ModelAttribute BenchmarkQuery query,
                                              @Valid @ParameterObject @ModelAttribute ArtifactFilters filters) {
        return ResultVO.success(service.artifacts(query, filters));
    }
}
