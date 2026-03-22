package com.ultimate_kevin.mirror_moon_engine.skill.effect;

import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillTemplate;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * 效果执行调度器 — 施法成功后遍历执行技能模板中的所有效果
 */
public final class SkillEffectExecutor {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    private SkillEffectExecutor() {
    }

    /**
     * 执行技能的所有效果
     * @param caster   施法者
     * @param target   目标实体（可为 null）
     * @param template 技能模板
     */
    public static void executeAll(ServerPlayerEntity caster, LivingEntity target, SkillTemplate template) {
        List<SkillEffect> effects = template.effects();
        if (effects == null || effects.isEmpty()) {
            LOGGER.debug("[MirrorMoon] 技能 {} 无效果模块", template.id());
            return;
        }

        SkillEffectContext context = new SkillEffectContext(
                caster,
                target,
                caster.getServerWorld(),
                template.id()
        );

        for (SkillEffect effect : effects) {
            try {
                effect.execute(context);
            } catch (Exception e) {
                LOGGER.error("[MirrorMoon] 执行效果失败: skill={}, effect={}",
                        template.id(), effect.type().id(), e);
            }
        }
    }
}
