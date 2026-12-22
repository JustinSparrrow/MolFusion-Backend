package com.molfusion.modules.benchmark;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.molfusion.modules.benchmark.BenchmarkVO.*;
import com.molfusion.modules.benchmark.dto.ArtifactFilters;
import com.molfusion.modules.benchmark.dto.BenchmarkQuery;
import com.molfusion.modules.benchmark.dto.MetricFilters;
import com.molfusion.modules.benchmark.query.BenchmarkProductQuery;
import com.molfusion.modules.benchmark.query.MetricPagePlanner;
import com.molfusion.modules.benchmark.persistence.mapper.BenchmarkFigureMapper;
import com.molfusion.modules.benchmark.persistence.mapper.BenchmarkGeneratedMoleculeMapper.ProductCount;
import com.molfusion.modules.benchmark.persistence.mapper.BenchmarkGeneratedMoleculeMapper;
import com.molfusion.modules.benchmark.persistence.mapper.BenchmarkModelMetricMapper;
import com.molfusion.modules.benchmark.persistence.po.BenchmarkFigurePO;
import com.molfusion.modules.benchmark.persistence.po.BenchmarkGeneratedMoleculePO;
import com.molfusion.modules.benchmark.persistence.po.BenchmarkModelMetricPO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.ConcurrentLruCache;
import org.springframework.util.function.SingletonSupplier;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Benchmark 只读查询的应用编排：管理目录与产物总数的进程内缓存，协同只读目录、文件索引与 Mapper，
 * 决定空页短路并装配分页 VO。SQL 条件、排序与深页规划不在此层。
 */
@Slf4j
@Service
class BenchmarkServiceImpl implements BenchmarkService {
    private static final int PRODUCT_COUNT_CACHE_SIZE = 256;

    private final BenchmarkModelMetricMapper metricMapper;
    private final BenchmarkFigureMapper figureMapper;
    private final BenchmarkGeneratedMoleculeMapper moleculeMapper;
    private final BenchmarkArtifactStore artifacts;
    private final SingletonSupplier<BenchmarkCatalog> catalog;
    private final ConcurrentLruCache<BenchmarkQuery, SingletonSupplier<Long>> productCounts;

    public BenchmarkServiceImpl(BenchmarkModelMetricMapper metricMapper, BenchmarkFigureMapper figureMapper,
                                BenchmarkGeneratedMoleculeMapper moleculeMapper, BenchmarkArtifactStore artifacts) {
        this.metricMapper = metricMapper;
        this.figureMapper = figureMapper;
        this.moleculeMapper = moleculeMapper;
        this.artifacts = artifacts;
        // 归档离线更新后重启；并发首次访问只构建一次目录。
        catalog = SingletonSupplier.of(this::loadCatalog);
        // 同一筛选条件的不同页共享总数；分页查询不再重复 COUNT。
        productCounts = new ConcurrentLruCache<>(PRODUCT_COUNT_CACHE_SIZE,
                key -> SingletonSupplier.of(() -> moleculeMapper.selectCount(BenchmarkProductQuery.filter(key))));
    }

    private BenchmarkCatalog loadCatalog() {
        long start = System.nanoTime();
        var groups = metricMapper.selectGroups();
        long metrics = System.nanoTime();
        var figureRows = figureMapper.selectList(new LambdaQueryWrapper<BenchmarkFigurePO>()
                .select(BenchmarkFigurePO::getFigureCode, BenchmarkFigurePO::getTaskType,
                        BenchmarkFigurePO::getMethodName, BenchmarkFigurePO::getFigureTitle,
                        BenchmarkFigurePO::getMetricScope, BenchmarkFigurePO::getFilePath)
                .orderByAsc(BenchmarkFigurePO::getId));
        long figures = System.nanoTime();
        var products = moleculeMapper.selectProductCounts().stream().collect(Collectors.toMap(
                row -> new BenchmarkCatalog.Method(row.taskType(), row.methodName()), ProductCount::entries));
        long counts = System.nanoTime();
        var loaded = new BenchmarkCatalog(groups, figureRows, products);
        long end = System.nanoTime();
        log.info("Benchmark catalog (ms) groups={} figures={} products={} assembly={} total={}",
                (metrics - start) / 1_000_000, (figures - metrics) / 1_000_000,
                (counts - figures) / 1_000_000, (end - counts) / 1_000_000, (end - start) / 1_000_000);
        return loaded;
    }

    @Override
    public Overview overview() {
        return catalog.obtain().overview();
    }

    @Override
    public Page<Figure> figures(BenchmarkQuery query) {
        return catalog.obtain().figures(query);
    }

    @Override
    public MetricPage metrics(BenchmarkQuery query, MetricFilters filters) {
        var selection = catalog.obtain().select(query, filters);
        var range = selection.range();
        List<Metric> rows = query.offset() >= range.total() ? List.of()
                : metricMapper.selectMetricsPage(MetricPagePlanner.plan(query, filters, range))
                        .stream().map(BenchmarkServiceImpl::toMetric).toList();
        return new MetricPage(rows, range.total(), query.page(), query.size(), selection.options(), selection.ranking());
    }

    @Override
    public Page<Product> products(BenchmarkQuery query) {
        long total = productCounts.get(BenchmarkProductQuery.countKey(query)).obtain();
        List<Product> rows = query.offset() >= total ? List.of()
                : moleculeMapper.selectPage(BenchmarkProductQuery.pageRequest(query),
                                BenchmarkProductQuery.pageFilter(query))
                        .getRecords().stream().map(BenchmarkServiceImpl::toProduct).toList();
        return new Page<>(rows, total, query.page(), query.size());
    }

    @Override
    public Page<Artifact> artifacts(BenchmarkQuery query, ArtifactFilters filters) {
        String q = query.q().toLowerCase(Locale.ROOT);
        List<Artifact> matches = artifacts.list().stream()
                .filter(f -> filters.kind().isEmpty() || filters.kind().equals(f.kind()))
                .filter(f -> filters.status().isEmpty() || filters.status().equals(f.status()))
                .filter(f -> f.taskType().equals(query.taskType()))
                .filter(f -> query.method().isEmpty() || f.method().equals(query.method()))
                .filter(f -> f.method().toLowerCase(Locale.ROOT).contains(q)
                        || f.filePath().toLowerCase(Locale.ROOT).contains(q))
                .toList();
        return new Page<>(matches.stream().skip(query.offset()).limit(query.size()).toList(),
                matches.size(), query.page(), query.size());
    }

    private static Metric toMetric(BenchmarkModelMetricPO po) {
        return new Metric(po.getMetricCode(), po.getTaskType(), text(po.getMethodName()), text(po.getRunName()),
                po.getRoundNo(), po.getMetricScope(), text(po.getTargetLabel()), po.getMetricName(),
                po.getMetricValue(), text(po.getMetricText()), text(po.getSourceFile()));
    }

    private static Product toProduct(BenchmarkGeneratedMoleculePO po) {
        return new Product(po.getGeneratedCode(), po.getTaskType(), text(po.getMethodName()), text(po.getTargetLabel()),
                text(po.getMoleculeLabel()), text(po.getSmiles()), text(po.getFilePath()), text(po.getFileType()));
    }

    private static String text(String value) {
        return Objects.toString(value, "");
    }
}
