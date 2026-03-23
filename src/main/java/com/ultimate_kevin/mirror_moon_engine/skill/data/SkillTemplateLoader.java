package com.ultimate_kevin.mirror_moon_engine.skill.data;

import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillTemplate;
import com.ultimate_kevin.mirror_moon_engine.skill.runtime.SkillTemplateRegistry;

import java.nio.file.Path;
import java.util.List;

/**
 * 技能模板 JSON 加载器
 * 扫描 config/mirror_moon_engine/workspace/skill_templates/ 目录
 */
public final class SkillTemplateLoader extends AbstractJsonDataLoader<SkillTemplate> {

    /** 默认加载目录 */
    public static final Path DEFAULT_DIR = Path.of("config", "mirror_moon_engine", "workspace", "skill_templates");

    public SkillTemplateLoader() {
        this(DEFAULT_DIR);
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
