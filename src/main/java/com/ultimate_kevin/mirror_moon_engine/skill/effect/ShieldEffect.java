package com.ultimate_kevin.mirror_moon_engine.skill.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.ultimate_kevin.mirror_moon_engine.skill.attribute.CombatAttributes;
import com.ultimate_kevin.mirror_moon_engine.skill.buff.BuffContainer;
import com.ultimate_kevin.mirror_moon_engine.skill.buff.BuffDefinition;
import com.ultimate_kevin.mirror_moon_engine.skill.buff.BuffRegistry;
import com.ultimate_kevin.mirror_moon_engine.skill.player.ISkillPlayerDataHolder;
import com.ultimate_kevin.mirror_moon_engine.skill.player.SkillPlayerData;
import net.minecraft.server.network.ServerPlayerEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 护盾效果模块 — 通过施加护盾 Buff 来提供伤害吸收层
 * 护盾值 = baseValue + spellCoeff * spellPower
 */
public record ShieldEffect(
        float baseValue,
        float spellCoeff,
        String shieldBuffId
) implements SkillEffect {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    public static final SkillEffectType<ShieldEffect> TYPE = SkillEffectType.register("shield", CODEC());

    private static Codec<ShieldEffect> CODEC() {
        return RecordCodecBuilder.create(instance -> instance.group(
                Codec.FLOAT.optionalFieldOf("base_value", 0f).forGetter(ShieldEffect::baseValue),
                Codec.FLOAT.optionalFieldOf("spell_coeff", 0f).forGetter(ShieldEffect::spellCoeff),
                Codec.STRING.optionalFieldOf("shield_buff_id", "mm:shield").forGetter(ShieldEffect::shieldBuffId)
        ).apply(instance, ShieldEffect::new));
    }

    @Override
    public SkillEffectType<?> type() { return TYPE; }

    @Override
    public void execute(SkillEffectContext context) {
        ServerPlayerEntity caster = context.caster();
        CombatAttributes attrs = ISkillPlayerDataHolder.getOrCreate(caster).getCombatAttributes();

        // 计算护盾值
        float shieldValue = baseValue + spellCoeff * attrs.getSpellPower();
        if (shieldValue <= 0) {
            LOGGER.debug("[MirrorMoon] ShieldEffect 跳过：护盾值 <= 0");
            return;
        }

        // 施加护盾 Buff
        BuffDefinition shieldDef = BuffRegistry.get(shieldBuffId);
        if (shieldDef == null) {
            LOGGER.warn("[MirrorMoon] ShieldEffect 跳过：未找到护盾 Buff 定义 {}", shieldBuffId);
            return;
        }

        SkillPlayerData data = ISkillPlayerDataHolder.getOrCreate(caster);
        BuffContainer container = data.getBuffContainer();
        container.addBuff(shieldDef, caster.getUuid());

        // TODO: 将 shieldValue 存储到护盾 Buff 实例的扩展字段中
        // Phase 2 暂用日志记录，后续通过 BuffInstance 扩展字段管理护盾值

        LOGGER.debug("[MirrorMoon] ShieldEffect: player={}, shieldValue={}, buffId={}",
                caster.getName().getString(), shieldValue, shieldBuffId);
    }

    public static void init() {}
}
