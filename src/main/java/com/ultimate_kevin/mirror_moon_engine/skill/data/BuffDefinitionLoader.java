package com.ultimate_kevin.mirror_moon_engine.skill.data;

import com.ultimate_kevin.mirror_moon_engine.skill.buff.BuffDefinition;
import com.ultimate_kevin.mirror_moon_engine.skill.buff.BuffRegistry;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;
import java.util.List;

/**
 * BuffDefinition JSON 加载器
 * 扫描 config/mirror_moon_engine/workspace/buff_definitions/ 目录
 */
public final class BuffDefinitionLoader extends AbstractJsonDataLoader<BuffDefinition> {

    /** 获取默认加载目录（延迟到调用时解析） */
    public static Path getDefaultDir() {
        return FabricLoader.getInstance().getConfigDir()
                .resolve("mirror_moon_engine").resolve("workspace").resolve("buff_definitions");
    }

    public BuffDefinitionLoader() {
        this(getDefaultDir());
    }

    public BuffDefinitionLoader(Path directory) {
        super("Buff", BuffDefinition.CODEC, directory);
    }

    @Override
    protected String extractId(BuffDefinition data) {
        return data.id();
    }

    /**
     * 加载并注册到全局 BuffRegistry
     * @return 加载结果列表
     */
    public List<DataLoadResult> loadAndRegister() {
        return loadAll((_id, definition) -> BuffRegistry.register(definition));
    }
}
