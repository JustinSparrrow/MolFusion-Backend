package com.molfusion.modules.export.strategy;

import com.molfusion.modules.export.api.ExportRequest;
import com.molfusion.modules.export.api.ExportResult;

public interface ExportStrategy {
    // 统一的策略执行入口
    ExportResult execute(ExportRequest request);
}
