# MolFusion Backend

面向分子与靶点检索的 Java 后端，提供跨实体搜索、评测指标查询、可视化统计和异步文件导出。

**Java 17 · Spring Boot 4 · MyBatis-Plus · MySQL 8 · Redis 7 · JUnit Jupiter**

这个公开版可以从空库启动。[建表脚本](db/schema.sql) 只定义 9 张表和索引。仓库不包含业务记录、分子结构文件、评测结果、模型权重或导出文件。测试使用模拟对象和虚构输入。

## 核心设计

| 问题 | 实现 | 源码入口 |
| --- | --- | --- |
| 如何减少跨表检索的开销？ | 先查 Redis。缓存未命中时，明确的编号路由到单表，普通关键词交给线程池并发查询四类实体。 | [FuzzySearchUseCase](src/main/java/com/molfusion/modules/asset/search/FuzzySearchUseCase.java) |
| 查询靠近末尾的页面时，如何减少跳过的记录数？ | 比较从首尾两端读取的偏移量。尾端更近时反向取数，再按请求顺序输出。 | [MetricPagePlanner](src/main/java/com/molfusion/modules/benchmark/query/MetricPagePlanner.java) · [SQL](src/main/resources/mapper/BenchmarkModelMetricMapper.xml) |
| ZIP 导出过程中服务重启怎么办？ | 将任务状态与输入 ID 持久化。启动时重新排队中断任务，按主键分批提交，定时清理过期文件。 | [ExportTask](src/main/java/com/molfusion/modules/export/domain/ExportTask.java) · [ZipRecovery](src/main/java/com/molfusion/modules/export/worker/ZipRecovery.java) |
| 如何控制接口访问频率？ | 用 Spring AOP 和 Redis 按接口类别分别限制搜索、导出和结构文件读取。 | [RateLimitAspect](src/main/java/com/molfusion/common/aop/RateLimitAspect.java) |

## 运行测试

使用 JDK 17，设置好 JAVA_HOME。首次运行 Maven Wrapper 需要联网下载依赖。单元测试无需启动 MySQL 或 Redis。

~~~sh
./mvnw verify
~~~

Windows PowerShell 使用 `.\mvnw.cmd verify`。测试覆盖任务状态转换、导出异常处理、缓存降级、限流和 Mapper 约束等。JaCoCo 报告位于 `target/site/jacoco/index.html`。

## 启动本地 API

安装 Docker Compose v2，在项目根目录打开终端。先生成本次开发环境的数据库密码，后续命令在同一个终端执行。

**PowerShell**

~~~powershell
$env:MOLFUSION_DATASOURCE_PASSWORD = [guid]::NewGuid().ToString("N")
docker compose up -d --wait
.\mvnw.cmd spring-boot:run
~~~

**Linux / macOS**

~~~sh
export MOLFUSION_DATASOURCE_PASSWORD="$(openssl rand -hex 24)"
docker compose up -d --wait
./mvnw spring-boot:run
~~~

MySQL 和 Redis 分别绑定本机 13306 和 16379 端口。已有数据库重启时请沿用初始化密码。应用默认使用 dev 配置，监听 127.0.0.1:9090。

打开 [Swagger UI](http://localhost:9090/swagger-ui.html) 或 [OpenAPI JSON](http://localhost:9090/v3/api-docs)。可在浏览器直接访问以下接口验证空库行为。

| 请求 | 预期结果 |
| --- | --- |
| [全局检索](http://localhost:9090/api/search/fuzzy?keyword=demo) | 分子、靶点、病毒和细菌列表均为空 |
| [仪表盘统计](http://localhost:9090/api/visualization/dashboard/stats) | 各实体计数为零 |
| [评测概览](http://localhost:9090/api/benchmark/overview) | 方法和指标列表为空 |

要获取结构文件或导出实际内容，需要自行提供有权使用的记录和媒体文件。评测文件扫描默认没有方法目录映射，可通过 `app.benchmark.methods.<task>.<folder>` 配置展示名。媒体与导出目录分别默认为 `runtime/media` 和 `runtime/exports`。

按 Ctrl+C 停止应用，再执行 `docker compose down` 关闭本地依赖。该配置仅供本机开发，业务接口允许匿名访问，请勿直接暴露到公网。
