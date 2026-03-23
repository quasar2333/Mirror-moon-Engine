package com.ultimate_kevin.mirror_moon_engine.skill.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * 通用 JSON 数据加载器基类
 * 扫描指定目录中的 .json 文件，使用 Codec 解码并注册到目标注册表
 *
 * @param <T> 要加载的数据类型
 */
public abstract class AbstractJsonDataLoader<T> {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    private final String loaderName;
    private final Codec<T> codec;
    private final Path directory;

    protected AbstractJsonDataLoader(String loaderName, Codec<T> codec, Path directory) {
        this.loaderName = loaderName;
        this.codec = codec;
        this.directory = directory;
    }

    /**
     * 从目录加载所有 JSON 文件
     * @param registrar 成功解码后的注册回调 (dataId, data)
     * @return 所有文件的加载结果
     */
    public List<DataLoadResult> loadAll(BiConsumer<String, T> registrar) {
        List<DataLoadResult> results = new ArrayList<>();

        if (!Files.isDirectory(directory)) {
            try {
                Files.createDirectories(directory);
                LOGGER.info("[DataLoader] {} 目录已自动创建: {}", loaderName, directory.toAbsolutePath());
            } catch (IOException e) {
                LOGGER.error("[DataLoader] {} 目录创建失败: {} — {}", loaderName, directory.toAbsolutePath(), e.getMessage());
            }
            return results;
        }

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory, "*.json")) {
            for (Path file : stream) {
                results.add(loadSingle(file, registrar));
            }
        } catch (IOException e) {
            LOGGER.error("[DataLoader] {} 目录扫描失败: {}", loaderName, e.getMessage());
        }

        // 汇总日志
        long successCount = results.stream().filter(DataLoadResult::isSuccess).count();
        long failCount = results.size() - successCount;
        LOGGER.info("[DataLoader] {} 加载完成: 成功={}, 失败={}", loaderName, successCount, failCount);

        return results;
    }

    /**
     * 加载单个 JSON 文件
     */
    private DataLoadResult loadSingle(Path file, BiConsumer<String, T> registrar) {
        String fileName = file.getFileName().toString();

        try {
            String content = Files.readString(file, StandardCharsets.UTF_8);
            JsonElement json = JsonParser.parseString(content);

            return codec.parse(JsonOps.INSTANCE, json)
                    .resultOrPartial(error ->
                            LOGGER.warn("[DataLoader] {} 解码失败: {} — {}", loaderName, fileName, error))
                    .map(data -> {
                        String dataId = extractId(data);
                        registrar.accept(dataId, data);
                        LOGGER.info("[DataLoader] 加载{}: {}", loaderName, dataId);
                        return DataLoadResult.success(fileName, dataId);
                    })
                    .orElse(DataLoadResult.error(fileName, DataLoadResult.Status.DECODE_ERROR,
                            "Codec 解码失败"));
        } catch (com.google.gson.JsonSyntaxException e) {
            LOGGER.warn("[DataLoader] {} JSON 语法错误: {} — {}", loaderName, fileName, e.getMessage());
            return DataLoadResult.error(fileName, DataLoadResult.Status.DECODE_ERROR, e.getMessage());
        } catch (IOException e) {
            LOGGER.error("[DataLoader] {} 文件读取失败: {} — {}", loaderName, fileName, e.getMessage());
            return DataLoadResult.error(fileName, DataLoadResult.Status.IO_ERROR, e.getMessage());
        } catch (Exception e) {
            // 兜底：DISPATCH_CODEC 遇到未知类型时直接抛 IllegalArgumentException
            LOGGER.error("[DataLoader] {} 解码异常: {} — {}", loaderName, fileName, e.getMessage());
            return DataLoadResult.error(fileName, DataLoadResult.Status.DECODE_ERROR, e.getMessage());
        }
    }

    /**
     * 从解码后的数据中提取唯一标识符
     */
    protected abstract String extractId(T data);

    public Path getDirectory() {
        return directory;
    }
}
