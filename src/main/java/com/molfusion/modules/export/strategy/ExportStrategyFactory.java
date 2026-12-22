package com.molfusion.modules.export.strategy;

import com.molfusion.common.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Map;

@Component
public class ExportStrategyFactory {

    // Spring 自动将实现了 ExportStrategy 的 Bean 注入到 Map 中
    // Key 是 Bean 的名称（如 excelExportStrategy, zipExportStrategy）
    private final Map<String, ExportStrategy> strategyMap;

    public ExportStrategyFactory(Map<String, ExportStrategy> strategyMap) {
        this.strategyMap = strategyMap;
    }

    public ExportStrategy getStrategy(String exportType) {
        String beanName = exportType.toLowerCase(Locale.ROOT) + "ExportStrategy";
        ExportStrategy strategy = strategyMap.get(beanName);
        if (strategy == null) {
            throw new BusinessException(400, "不支持的导出类型: " + exportType);
        }
        return strategy;
    }
}
