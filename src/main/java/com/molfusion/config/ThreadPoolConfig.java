package com.molfusion.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

@EnableAsync // 开启异步支持
@Configuration
public class ThreadPoolConfig {

    @Bean("searchThreadPool")
    public Executor searchThreadPool() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        // 核心线程数设置大一点，因为查库是 IO 密集型操作 (假设系统 CPU 为 8 核，设置为 16~32 较好)
        executor.setCorePoolSize(16);
        // 最大线程数
        executor.setMaxPoolSize(32);
        // 缓冲队列，防止瞬间并发把数据库压垮
        executor.setQueueCapacity(200);
        // 线程名前缀，方便打日志排查问题
        executor.setThreadNamePrefix("SearchAsync-");
        // 拒绝策略：如果队列满了，让 Tomcat 的 HTTP 线程自己去查，保证业务不丢
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        return executor;
    }

    @Bean("exportThreadPool")
    public Executor exportThreadPool() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("ExportWorker-");
        // 拒绝策略：由调用线程（提交任务的线程）直接执行该任务
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        return executor;
    }
}