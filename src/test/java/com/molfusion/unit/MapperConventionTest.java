package com.molfusion.unit;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** 统一约定：九张表的数据层全部由生成器产出；简单查询用 Wrapper，定制 SQL 只追加到同名 XML。 */
class MapperConventionTest {
    private static final Path JAVA = Path.of("src/main/java/com/molfusion");
    private static final Pattern MAPPER = Pattern.compile(
            "public interface (\\w+Mapper) extends BaseMapper<(\\w+PO)>");
    private static final Pattern ENTITY = Pattern.compile("@TableName\\(\\s*\"(\\w+)\"\\s*\\)");
    private static final Pattern SQL_ANNOTATION = Pattern.compile(
            "@(?:Select|Insert|Update|Delete|SelectProvider|InsertProvider|UpdateProvider|DeleteProvider)\\b");
    private static final Pattern NAMESPACE = Pattern.compile("<mapper\\s+namespace=\"([^\"]+)\">");

    @Test
    void everyTableHasOneGeneratedStyleBaseMapper() throws IOException {
        List<String> entities;
        try (Stream<Path> files = Files.walk(JAVA.resolve("modules"))) {
            entities = files.filter(file -> file.toString().endsWith("PO.java"))
                    .filter(file -> ENTITY.matcher(read(file)).find())
                    .map(file -> file.getFileName().toString().replace(".java", ""))
                    .sorted().toList();
        }
        assertThat(entities).isNotEmpty();

        List<String> mapperEntities = new ArrayList<>();
        try (Stream<Path> files = Files.walk(JAVA.resolve("modules"))) {
            for (Path file : files.filter(path -> path.getParent().endsWith(Path.of("persistence", "mapper")))
                    .filter(path -> path.toString().endsWith("Mapper.java")).toList()) {
                String source = read(file);
                var matcher = MAPPER.matcher(source);
                assertThat(matcher.find()).as(file + " 应继承 BaseMapper").isTrue();
                assertThat(source).as(file + " 应由 @Mapper 标记").contains("@Mapper");
                assertThat(SQL_ANNOTATION.matcher(source).find()).as(file + " 的 SQL 应放入 XML").isFalse();
                assertThat(file.getParent().resolveSibling("po").resolve(matcher.group(2) + ".java"))
                        .as("Mapper 与对应的 PO 应位于同一个模块的持久层").isRegularFile();
                mapperEntities.add(matcher.group(2));
            }
        }
        assertThat(mapperEntities.stream().sorted().toList()).containsExactlyElementsOf(entities);
    }

    @Test
    void everyMapperXmlUsesAnExistingMapperNamespace() throws IOException {
        List<String> namespaces = new ArrayList<>();
        Path xmlFolder = Path.of("src/main/resources/mapper");
        try (Stream<Path> files = Files.list(xmlFolder)) {
            for (Path file : files.filter(path -> path.toString().endsWith("Mapper.xml")).toList()) {
                String xml = read(file);
                var matcher = NAMESPACE.matcher(xml);
                assertThat(matcher.find()).as(file + " 应声明 Mapper namespace").isTrue();
                String namespace = matcher.group(1);
                assertThat(file.getFileName().toString())
                        .isEqualTo(namespace.substring(namespace.lastIndexOf('.') + 1) + ".xml");
                assertThat(xml).contains("type=\"" + namespace.replace(".mapper.", ".po.").replaceFirst("Mapper$", "PO") + "\"");
                namespaces.add(namespace);
                assertThat(Files.isRegularFile(JAVA.resolve(namespace
                                .substring("com.molfusion.".length()).replace('.', '/') + ".java")))
                        .as(file + " 的 namespace 必须对应 Mapper 接口").isTrue();
            }
        }
        assertThat(namespaces).containsExactlyInAnyOrder(
                "com.molfusion.modules.asset.persistence.mapper.BacteriaMapper",
                "com.molfusion.modules.export.persistence.mapper.ExportTaskMapper",
                "com.molfusion.modules.asset.persistence.mapper.InteractionMapper",
                "com.molfusion.modules.asset.persistence.mapper.MoleculeMapper",
                "com.molfusion.modules.asset.persistence.mapper.TargetMapper",
                "com.molfusion.modules.asset.persistence.mapper.VirusMapper",
                "com.molfusion.modules.benchmark.persistence.mapper.BenchmarkFigureMapper",
                "com.molfusion.modules.benchmark.persistence.mapper.BenchmarkModelMetricMapper",
                "com.molfusion.modules.benchmark.persistence.mapper.BenchmarkGeneratedMoleculeMapper");
        assertThat(Files.isRegularFile(xmlFolder.resolve("BenchmarkMapper.xml"))).isFalse();
    }

    private static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new IllegalArgumentException("读取失败: " + file, e);
        }
    }
}
