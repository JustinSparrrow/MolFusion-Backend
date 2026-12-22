package com.molfusion.modules.asset.search;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.molfusion.modules.asset.dto.BatchSearchRequest;
import com.molfusion.modules.asset.dto.PreciseSearchRequest;
import com.molfusion.modules.asset.vo.GlobalSearchVO;

import java.util.Map;

interface SearchService {
    // 功能一 (UC-1.1)：首页全局模糊搜索 (启发式预测 + 并行查询)
    GlobalSearchVO fuzzyGlobalSearch(String keyword);

    // 功能二 (UC-1.2)：全实体精确搜索 (逻辑连表，动态回填关联生态)
    Page<?> preciseSearch(PreciseSearchRequest query);

    // 功能三 (UC-1.3)：高通量批量匹配 (支持所有实体)
    Map<String, Object> batchSearch(BatchSearchRequest request);
}
