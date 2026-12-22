package com.molfusion.modules.asset.visualization;

import com.molfusion.common.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/** 结构文件读取适配器。输入流由本类关闭，输出流归调用方所有。 */
@Component
class ModelStore {
    private final Path media;
    private final long maxBytes;
    private final List<String> allowedHosts;

    public ModelStore(@Value("${app.media-storage-dir}") String media,
                      @Value("${app.security.max-model-stream-bytes}") long maxBytes,
                      @Value("${app.security.allowed-model-hosts}") String hosts) {
        this.media = Path.of(media).toAbsolutePath().normalize();
        this.maxBytes = maxBytes;
        this.allowedHosts = Arrays.stream(hosts.split(",")).map(String::trim).toList();
    }

    public void copyTo(String location, OutputStream output) {
        try {
            if (location.startsWith("/") && !location.startsWith("//")) {
                copyLocal(location, output);
            } else {
                copyRemote(URI.create(location), output);
            }
        } catch (IllegalArgumentException e) {
            throw new BusinessException(400, "3D 结构文件地址无效");
        } catch (IOException e) {
            throw new BusinessException(502, "3D 结构文件读取失败");
        }
    }

    private void copyLocal(String location, OutputStream output) throws IOException {
        String relative = location.substring(location.startsWith("/media/") ? "/media/".length() : 1);
        Path file = media.resolve(relative).normalize();
        if (!file.startsWith(media)) throw new BusinessException(400, "3D 结构文件地址无效");
        if (!Files.isRegularFile(file)) throw new BusinessException(404, "该分子暂无 3D 结构文件");
        Path real = file.toRealPath();
        if (!real.startsWith(media.toRealPath())) throw new BusinessException(400, "3D 结构文件地址无效");
        checkSize(Files.size(real));
        try (InputStream input = Files.newInputStream(real)) {
            transfer(input, output);
        }
    }

    private void copyRemote(URI uri, OutputStream output) throws IOException {
        if (!"https".equalsIgnoreCase(uri.getScheme()) && !"http".equalsIgnoreCase(uri.getScheme())) {
            throw new BusinessException(400, "3D 结构文件地址协议不被允许");
        }
        if (allowedHosts.stream().noneMatch(host -> host.equalsIgnoreCase(uri.getHost()))) {
            throw new BusinessException(400, "3D 结构文件来源不被允许");
        }
        var connection = (HttpURLConnection) uri.toURL().openConnection();
        try {
            connection.setConnectTimeout(3000);
            connection.setReadTimeout(10000);
            connection.setInstanceFollowRedirects(false);
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) throw new BusinessException(502, "3D 结构文件源站响应异常");
            checkSize(connection.getContentLengthLong());
            try (InputStream input = connection.getInputStream()) {
                transfer(input, output);
            }
        } finally {
            connection.disconnect();
        }
    }

    private void transfer(InputStream input, OutputStream output) throws IOException {
        byte[] buffer = new byte[8192];
        long total = 0;
        for (int n; (n = input.read(buffer)) != -1;) {
            total += n;
            checkSize(total);
            output.write(buffer, 0, n);
        }
        output.flush();
    }

    private void checkSize(long bytes) {
        if (bytes > maxBytes) throw new BusinessException(413, "3D 结构文件超过允许大小");
    }
}
