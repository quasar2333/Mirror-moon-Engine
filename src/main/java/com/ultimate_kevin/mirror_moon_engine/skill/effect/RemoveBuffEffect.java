package com.ultimate_kevin.mirror_moon_engine.skill.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.ultimate_kevin.mirror_moon_engine.skill.buff.BuffContainer;
import com.ultimate_kevin.mirror_moon_engine.skill.player.ISkillPlayerDataHolder;
import com.ultimate_kevin.mirror_moon_engine.skill.player.SkillPlayerData;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;

/**
 * 移除 Buff 效果模块 — 移除目标身上的指定 Buff 或按标签批量驱散
 */
public record RemoveBuffEffect(
        String buffId,
        String dispelTag,
        int maxDispelCount
) implements SkillEffect {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    public static final SkillEffectType<RemoveBuffEffect> TYPE = SkillEffectType.register("remove_buff", CODEC());

    private static Codec<RemoveBuffEffect> CODEC() {
        return RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.optionalFieldOf("buff_id", "").forGetter(RemoveBuffEffect::buffId),
                Codec.STRING.optionalFieldOf("dispel_tag", "").forGetter(RemoveBuffEffect::dispelTag),
                Codec.INT.optionalFieldOf("max_dispel_count", 1).forGetter(RemoveBuffEffect::maxDispelCount)
        ).apply(instance, RemoveBuffEffect::new));
    }

    @Override
    public SkillEffectType<?> type() { return TYPE; }

    @Override
    public void execute(SkillEffectContext context) {
        LivingEntity target = context.hasTarget() ? context.target() : context.caster();
        if (!(target instanceof ServerPlayerEntity serverPlayer)) {
            LOGGER.debug("[MirrorMoon] RemoveBuffEffect 跳过：目标非玩家");
            return;
        }

        SkillPlayerData data = ISkillPlayerDataHolder.getOrCreate(serverPlayer);
        BuffContainer container = data.getBuffContainer();

        // 按 ID 精确移除
        if (!buffId.isBlank()) {
            container.removeBuff(buffId);
            LOGGER.debug("[MirrorMoon] RemoveBuffEffect: 精确移除 buff={}", buffId);
            return;
        }

        // 按标签批量驱散
        if (!dispelTag.isBlank()) {
            int removed = container.dispelByTags(Set.of(dispelTag), maxDispelCount);
            LOGGER.debug("[MirrorMoon] RemoveBuffEffect: 标签驱散 tag={}, removed={}", dispelTag, removed);
        }
    }

    public static void init() {}
}
