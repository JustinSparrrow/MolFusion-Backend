package com.molfusion.modules.asset.visualization;

import com.molfusion.modules.asset.vo.DashboardStatsVO;
import com.molfusion.modules.asset.vo.TaxonomyNodeVO;
import org.springframework.stereotype.Service;

import java.io.OutputStream;
import java.util.List;

/**
 * 可视化模块对外门面：只做用例委托，自身不持有 Mapper、缓存或文件访问逻辑。
 * <ul>
 *     <li>大盘统计：{@link DashboardStatsService}</li>
 *     <li>分类导航树：{@link TaxonomyTreeService}</li>
 *     <li>3D 模型流：{@link ModelStreamService}</li>
 * </ul>
 */
@Service
class VisualizationServiceImpl implements VisualizationService {

    private final DashboardStatsService dashboardStatsService;
    private final TaxonomyTreeService taxonomyTreeService;
    private final ModelStreamService modelStreamService;

    public VisualizationServiceImpl(DashboardStatsService dashboardStatsService,
                                    TaxonomyTreeService taxonomyTreeService,
                                    ModelStreamService modelStreamService) {
        this.dashboardStatsService = dashboardStatsService;
        this.taxonomyTreeService = taxonomyTreeService;
        this.modelStreamService = modelStreamService;
    }

    @Override
    public DashboardStatsVO getDashboardStats() {
        return dashboardStatsService.getDashboardStats();
    }

    @Override
    public List<TaxonomyNodeVO> getTaxonomyTree() {
        return taxonomyTreeService.getTaxonomyTree();
    }

    @Override
    public void stream3DModel(Long moleculeId, OutputStream output) {
        modelStreamService.stream3DModel(moleculeId, output);
    }
}
