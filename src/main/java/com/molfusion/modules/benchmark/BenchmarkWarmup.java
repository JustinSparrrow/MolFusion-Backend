package com.molfusion.modules.benchmark;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.benchmark.warmup-enabled", matchIfMissing = true)
class BenchmarkWarmup {
    private final BenchmarkService benchmark;

    @Async("searchThreadPool")
    @EventListener(ApplicationReadyEvent.class)
    public void warmUp() {
        try {
            benchmark.overview();
        } catch (RuntimeException failure) {
            log.warn("Benchmark 预热失败，后续请求将重试加载", failure);
        }
    }
}
