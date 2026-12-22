package com.molfusion.modules.benchmark;

import com.molfusion.modules.benchmark.BenchmarkVO.Artifact;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.function.SingletonSupplier;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;

/**
 * 已交付文件的只读索引：与已入库的 CSV 行 / SDF 条目（/products）分开，首次访问时扫描白名单目录，
 * 只保留路径、类型与大小等元数据，不读取文件内容；查询参数不参与路径拼接。
 */
@Component
final class BenchmarkArtifactStore {
    private final Map<String, Map<String, String>> methods;
    private static final Map<String, Set<String>> FOLDERS = Map.of(
            "generated_molecules", Set.of("CSV", "SMI", "SMILES", "SDF", "TXT"),
            "metrics", Set.of("JSON", "TXT", "CSV"));

    private final Path media;
    private final SingletonSupplier<List<Artifact>> files = SingletonSupplier.of(this::index);

    public BenchmarkArtifactStore(@Value("${app.media-storage-dir}") String media,
                                  BenchmarkFolders folders) {
        this.methods = folders.getMethods();
        this.media = Path.of(media).toAbsolutePath().normalize();
    }

    public List<Artifact> list() {
        return files.obtain();
    }

    private List<Artifact> index() {
        List<Artifact> result = new ArrayList<>();
        try {
            if (!Files.isDirectory(media, NOFOLLOW_LINKS)) return List.of();
            Path root = media.toRealPath();
            Path benchmark = root.resolve("benchmark");
            if (!directory(benchmark)) return List.of();
            var metadata = readIndex(root.resolveSibling("dataset/benchmark/benchmark_sources.tsv"));
            Path computed = benchmark.resolve("computed_metrics");
            if (directory(computed)) {
                collect(root, computed, "", "", Set.of("CSV"), "", metadata, result);
            }
            for (var task : methods.entrySet()) {
                Path taskDir = benchmark.resolve(task.getKey());
                if (!directory(taskDir)) continue;
                for (var method : task.getValue().entrySet()) {
                    Path methodDir = taskDir.resolve(method.getKey());
                    if (!directory(methodDir)) continue;
                    for (var folder : FOLDERS.entrySet()) {
                        collect(root, methodDir.resolve(folder.getKey()), task.getKey().toUpperCase(Locale.ROOT),
                                method.getValue(), folder.getValue(),
                                folder.getKey().equals("generated_molecules") ? "PRODUCT" : "REPORT", metadata, result);
                    }
                }
            }
        } catch (IOException ex) {
            throw new UncheckedIOException("无法读取历史文件清单", ex);
        }
        result.sort(Comparator.comparing(Artifact::filePath));
        return List.copyOf(result);
    }

    // 逐层校验包括 Windows 目录联接在内的重定向，禁止经过链接再进入真实目录。
    private static boolean directory(Path path) throws IOException {
        return Files.isDirectory(path, NOFOLLOW_LINKS) && path.toRealPath().equals(path);
    }

    // The manifest annotates files discovered under the allowed roots. Never resolve paths from a TSV row.
    private record Source(String task, String method, String kind, String status, String related, long size) {}

    private static Map<String, Source> readIndex(Path path) throws IOException {
        if (!Files.isRegularFile(path, NOFOLLOW_LINKS)) return Map.of();
        Map<String, Source> entries = new HashMap<>();
        var lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !lines.get(0).equals("path\ttask\tmethod\tkind\tstatus\trelated\tsize")) {
            throw new IOException("Invalid benchmark source index header");
        }
        for (int i = 1; i < lines.size(); i++) {
            String[] fields = lines.get(i).split("\t", -1);
            if (fields.length != 7 || entries.containsKey(fields[0])) {
                throw new IOException("Invalid benchmark source index row " + (i + 1));
            }
            entries.put(fields[0], new Source(fields[1], fields[2], fields[3], fields[4],
                    fields[5], Long.parseLong(fields[6])));
        }
        return entries;
    }

    private static void collect(Path root, Path dir, String task, String method, Set<String> extensions,
                                String fallbackKind, Map<String, Source> metadata, List<Artifact> result) throws IOException {
        if (!directory(dir)) return;
        try (var entries = Files.newDirectoryStream(dir)) {
            for (Path entry : entries) {
                BasicFileAttributes attrs = Files.readAttributes(entry, BasicFileAttributes.class, NOFOLLOW_LINKS);
                if (attrs.isDirectory()) {
                    collect(root, entry, task, method, extensions, fallbackKind, metadata, result);
                } else if (attrs.isRegularFile()) {
                    String name = entry.getFileName().toString();
                    int dot = name.lastIndexOf('.');
                    if (dot <= 0) continue;
                    String type = name.substring(dot + 1).toUpperCase(Locale.ROOT);
                    if (!extensions.contains(type) || !entry.toRealPath().equals(entry)) continue;
                    String url = "/media/" + root.relativize(entry).toString().replace('\\', '/');
                    String code = "ART_" + UUID.nameUUIDFromBytes(url.getBytes(StandardCharsets.UTF_8));
                    Source info = metadata.get(url);
                    if ("CSV".equals(type) && info != null) {
                        if (attrs.size() != info.size()) throw new IOException("Outdated benchmark index: " + url);
                        result.add(new Artifact(code, info.task(), info.method(), url, type, attrs.size(),
                                info.kind(), info.status(), info.related()));
                    } else if (!task.isEmpty() && (!"CSV".equals(type) || "PRODUCT".equals(fallbackKind))) {
                        String status = "SDF".equals(type) ? "INDEXED" : "ARCHIVE_ONLY";
                        result.add(new Artifact(code, task, method, url, type, attrs.size(), fallbackKind, status, ""));
                    }
                }
            }
        }
    }
}
