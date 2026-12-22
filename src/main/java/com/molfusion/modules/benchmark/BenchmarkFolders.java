package com.molfusion.modules.benchmark;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
@ConfigurationProperties(prefix = "app.benchmark")
public class BenchmarkFolders {
    private final Map<String, Map<String, String>> methods = new HashMap<>();

    public Map<String, Map<String, String>> getMethods() {
        return methods;
    }
}
