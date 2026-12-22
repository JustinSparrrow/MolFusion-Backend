package com.molfusion;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.LocalDate;

@SpringBootApplication
@EnableScheduling
@MapperScan(basePackages = {
        "com.molfusion.modules.asset.persistence.mapper",
        "com.molfusion.modules.benchmark.persistence.mapper",
        "com.molfusion.modules.export.persistence.mapper"
}, annotationClass = Mapper.class)
public class MolFusionApplication {

    public static void main(String[] args) {
        configureDefaultLogFiles();
        SpringApplication.run(MolFusionApplication.class, args);
    }

    private static void configureDefaultLogFiles() {
        String today = LocalDate.now().toString();
        System.setProperty("molfusion.default-log-file", "runtime/logs/molfusion-" + today + ".log");
        System.setProperty("molfusion.default-dev-log-file", "runtime/logs/molfusion-dev-" + today + ".log");
        System.setProperty("molfusion.default-prod-log-file", "/var/log/molfusion/molfusion-" + today + ".log");
    }

}
