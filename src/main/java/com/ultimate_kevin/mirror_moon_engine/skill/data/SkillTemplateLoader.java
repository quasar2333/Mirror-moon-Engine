package com.ultimate_kevin.mirror_moon_engine.skill.data;

import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillTemplate;
import com.ultimate_kevin.mirror_moon_engine.skill.runtime.SkillTemplateRegistry;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;
import java.util.List;

/**
 * 技能模板 JSON 加载器
 * 扫描 config/mirror_moon_engine/workspace/skill_templates/ 目录
 */
public final class SkillTemplateLoader extends AbstractJsonDataLoader<SkillTemplate> {

    /** 获取默认加载目录（延迟到调用时解析，避免 static 初始化时序问题） */
    public static Path getDefaultDir() {
        return FabricLoader.getInstance().getConfigDir()
                .resolve("mirror_moon_engine").resolve("workspace").resolve("skill_templates");
    }

    public SkillTemplateLoader() {
        this(getDefaultDir());
    }

    public SkillTemplateLoader(Path directory) {
        super("技能", SkillTemplate.CODEC, directory);
    }


    @Override
    protected String extractId(SkillTemplate data) {
        return data.id();
    }

    /**
     * 加载并注册到全局 SkillTemplateRegistry
     * @return 加载结果列表
     */
    public List<DataLoadResult> loadAndRegister() {
        return loadAll((_id, template) -> SkillTemplateRegistry.register(template));
    }
}
