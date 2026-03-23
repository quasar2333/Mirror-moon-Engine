package com.ultimate_kevin.mirror_moon_engine.skill.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.ultimate_kevin.mirror_moon_engine.skill.buff.BuffContainer;
import com.ultimate_kevin.mirror_moon_engine.skill.buff.BuffDefinition;
import com.ultimate_kevin.mirror_moon_engine.skill.buff.BuffRegistry;
import com.ultimate_kevin.mirror_moon_engine.skill.player.ISkillPlayerDataHolder;
import com.ultimate_kevin.mirror_moon_engine.skill.player.SkillPlayerData;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 施加 Buff 效果模块 — 对目标或自身施加指定 Buff
 */
public record ApplyBuffEffect(
        String buffId,
        int stacks,
        boolean applyToSelf
) implements SkillEffect {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    public static final SkillEffectType<ApplyBuffEffect> TYPE = SkillEffectType.register("apply_buff", CODEC());

    private static Codec<ApplyBuffEffect> CODEC() {
        return RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("buff_id").forGetter(ApplyBuffEffect::buffId),
                Codec.INT.optionalFieldOf("stacks", 1).forGetter(ApplyBuffEffect::stacks),
                Codec.BOOL.optionalFieldOf("apply_to_self", false).forGetter(ApplyBuffEffect::applyToSelf)
        ).apply(instance, ApplyBuffEffect::new));
    }

    @Override
    public SkillEffectType<?> type() { return TYPE; }

    @Override
    public void execute(SkillEffectContext context) {
        BuffDefinition def = BuffRegistry.get(buffId);
        if (def == null) {
            LOGGER.warn("[MirrorMoon] ApplyBuffEffect: 未找到 Buff 定义 {}", buffId);
            return;
        }

        // 确定 Buff 目标
        LivingEntity buffTarget = applyToSelf ? context.caster() : context.target();
        if (buffTarget == null || !buffTarget.isAlive()) {
            buffTarget = context.caster(); // 无目标时回退到自身
        }

        // 获取目标的 BuffContainer（仅支持玩家）
        if (buffTarget instanceof ServerPlayerEntity serverPlayer) {
            SkillPlayerData data = ISkillPlayerDataHolder.getOrCreate(serverPlayer);
            data.getBuffContainer().addBuff(def, context.caster().getUuid(), stacks);
            LOGGER.debug("[MirrorMoon] ApplyBuffEffect: buff={}, stacks={}, target={}",
                    buffId, stacks, serverPlayer.getName().getString());
        } else {
            LOGGER.debug("[MirrorMoon] ApplyBuffEffect 跳过：目标非玩家 ({})", buffTarget.getName().getString());
        }
    }

    public static void init() {}
}
