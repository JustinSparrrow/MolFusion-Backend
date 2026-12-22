package com.molfusion.modules.asset.visualization;

import com.molfusion.modules.asset.vo.DashboardStatsVO;
import com.molfusion.modules.asset.vo.TaxonomyNodeVO;

import java.io.OutputStream;
import java.util.List;

interface VisualizationService {
    // 功能一：获取大盘统计数据 (带 Redis 代理)
    DashboardStatsVO getDashboardStats();

    // 功能二：获取病原体层级导航树
    List<TaxonomyNodeVO> getTaxonomyTree();

    // 功能三：流式透传 3D 模型文件，防止 OOM
    void stream3DModel(Long moleculeId, OutputStream output);
}
