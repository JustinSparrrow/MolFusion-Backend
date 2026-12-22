package com.molfusion.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@ConditionalOnProperty(name = "springdoc.api-docs.enabled", havingValue = "true")
public class OpenApiConfig {

    @Value("${server.port:9090}")
    private int serverPort;

    @Bean
    public OpenAPI molFusionOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("MolFusion API")
                        .description("""
                                分子、靶点、病毒和细菌关系数据的后端 REST API。

                                ## 统一响应
                                除 **3D 结构流** 与 **Excel 导出** 外，接口均返回 JSON 包装 `ResultVO`：
                                - `code`：200 成功；业务错误时与 HTTP 状态码一致（400/404/429/500 等）
                                - `message`：提示信息
                                - `data`：业务数据
                                - `timestamp`：毫秒时间戳

                                ## 鉴权
                                当前阶段**无需登录**，公开路径见 Security 白名单；未开放路径返回 401。

                                ## 限流（Redis）
                                | 类型 | 默认窗口 | 默认上限 |
                                |------|----------|----------|
                                | 搜索 | 60s | 120 次 |
                                | 导出 | 60s | 20 次 |
                                | 3D 流 | 60s | 30 次 |
                                超限返回 HTTP 429，`code=429`。

                                ## 导入 Apifox
                                1. 启动服务（dev profile，端口 9090）
                                2. Apifox → 导入 → URL 导入：`http://localhost:9090/v3/api-docs`
                                3. 或分模块：`/v3/api-docs/01-search`、`02-visualization`、`03-export`、`04-benchmark`
                                4. 环境变量 `baseUrl` = `http://localhost:9090`

                                ## 特殊响应
                                - `GET .../3d-model`：二进制 SDF 流，**非 JSON**
                                - `POST .../prepare`（EXCEL）：直接返回 xlsx 文件流
                                - `POST .../prepare`（ZIP）：JSON 含 `ticketId`，轮询 `/fetch/{ticketId}`
                                """)
                        .version("2.0.0"))
                .servers(List.of(
                        new Server().url("http://localhost:" + serverPort).description("Local dev")
                ))
                .components(new Components()
                        .addSchemas("ResultVO", new ObjectSchema()
                                .addProperty("code", new IntegerSchema().example(200))
                                .addProperty("message", new StringSchema().example("Success"))
                                .addProperty("data", new ObjectSchema().description("业务数据"))
                                .addProperty("timestamp", new IntegerSchema().example(1710000000000L))));
    }

    @Bean
    public GroupedOpenApi searchApi() {
        return GroupedOpenApi.builder()
                .group("01-search")
                .displayName("搜索模块")
                .pathsToMatch("/api/search/**")
                .build();
    }

    @Bean
    public GroupedOpenApi visualizationApi() {
        return GroupedOpenApi.builder()
                .group("02-visualization")
                .displayName("可视化模块")
                .pathsToMatch("/api/visualization/**")
                .build();
    }

    @Bean
    public GroupedOpenApi exportApi() {
        return GroupedOpenApi.builder()
                .group("03-export")
                .displayName("导出模块")
                .pathsToMatch("/api/export/**")
                .build();
    }

    @Bean
    public GroupedOpenApi benchmarkApi() {
        return GroupedOpenApi.builder().group("04-benchmark").displayName("实验复现结果")
                .pathsToMatch("/api/benchmark/**").build();
    }
}
