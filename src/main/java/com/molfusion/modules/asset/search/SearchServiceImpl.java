package com.molfusion.modules.asset.search;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.molfusion.modules.asset.dto.BatchSearchRequest;
import com.molfusion.modules.asset.dto.PreciseSearchRequest;
import com.molfusion.modules.asset.vo.GlobalSearchVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 搜索服务薄门面：只做用例分派，不承载查询、缓存或关联装配逻辑。
 * <ul>
 *   <li>UC-1.1 全局模糊搜索 → {@link FuzzySearchUseCase}</li>
 *   <li>UC-1.2 全实体精确搜索 → {@link PreciseSearchUseCase}</li>
 *   <li>UC-1.3 高通量批量查询 → {@link BatchSearchUseCase}</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
class SearchServiceImpl implements SearchService {

    private final FuzzySearchUseCase fuzzySearchUseCase;
    private final PreciseSearchUseCase preciseSearchUseCase;
    private final BatchSearchUseCase batchSearchUseCase;

    @Override
    public GlobalSearchVO fuzzyGlobalSearch(String keyword) {
        return fuzzySearchUseCase.search(keyword);
    }

    @Override
    public Page<?> preciseSearch(PreciseSearchRequest query) {
        return preciseSearchUseCase.search(query);
    }

    @Override
    public Map<String, Object> batchSearch(BatchSearchRequest request) {
        return batchSearchUseCase.search(request);
    }
}
