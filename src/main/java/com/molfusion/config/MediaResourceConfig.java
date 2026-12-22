package com.molfusion.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class MediaResourceConfig implements WebMvcConfigurer {

    @Value("${app.media-storage-dir}")
    private String mediaStorageDir;

    @Value("${app.export.storage-dir}")
    private String exportStorageDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 导出 ZIP 与只读媒体使用独立的磁盘根目录。
        registry.addResourceHandler("/media/exports/**")
                .addResourceLocations(toFileLocation(exportStorageDir))
                .setCachePeriod(3600);

        // 分子/Benchmark 等静态资源：磁盘目录 media/ → URL /media/**
        registry.addResourceHandler("/media/**")
                .addResourceLocations(toFileLocation(mediaStorageDir))
                .setCachePeriod(3600);
    }

    private String toFileLocation(String dir) {
        String location = Path.of(dir).toAbsolutePath().normalize().toUri().toString();
        return location.endsWith("/") ? location : location + "/";
    }
}
