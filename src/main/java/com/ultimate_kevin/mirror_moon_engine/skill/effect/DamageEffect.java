package com.ultimate_kevin.mirror_moon_engine.skill.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 伤害效果模块 — 对目标造成伤害
 */
public record DamageEffect(
        DamageCategory damageCategory,
        float baseValue,
        float attackCoeff,
        float spellCoeff
) implements SkillEffect {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    /** 注册到效果类型系统 */
    public static final SkillEffectType<DamageEffect> TYPE = SkillEffectType.register("damage", CODEC());

    /** 伤害类型分类 */
    public enum DamageCategory {
        PHYSICAL("PHYSICAL"),
        SPELL("SPELL"),
        FIXED("FIXED");

        private final String serializedName;

        DamageCategory(String serializedName) {
            this.serializedName = serializedName;
        }

        public String serializedName() {
            return serializedName;
        }

        public static final Codec<DamageCategory> CODEC = Codec.STRING.comapFlatMap(
                name -> {
                    for (DamageCategory v : values()) {
                        if (v.serializedName.equals(name)) {
                            return com.mojang.serialization.DataResult.success(v);
                        }
                    }
                    return com.mojang.serialization.DataResult.error(() -> "Unknown damage category: " + name);
                },
                DamageCategory::serializedName
        );
    }

    // 自定义伤害类型注册 Key
    public static final RegistryKey<DamageType> SKILL_PHYSICAL = RegistryKey.of(
            RegistryKeys.DAMAGE_TYPE, new Identifier("mirror_moon_engine", "skill_physical"));
    public static final RegistryKey<DamageType> SKILL_SPELL = RegistryKey.of(
            RegistryKeys.DAMAGE_TYPE, new Identifier("mirror_moon_engine", "skill_spell"));
    public static final RegistryKey<DamageType> SKILL_FIXED = RegistryKey.of(
            RegistryKeys.DAMAGE_TYPE, new Identifier("mirror_moon_engine", "skill_fixed"));

    private static Codec<DamageEffect> CODEC() {
        return RecordCodecBuilder.create(instance -> instance.group(
                DamageCategory.CODEC.fieldOf("damage_category").forGetter(DamageEffect::damageCategory),
                Codec.FLOAT.optionalFieldOf("base_value", 0f).forGetter(DamageEffect::baseValue),
                Codec.FLOAT.optionalFieldOf("attack_coeff", 0f).forGetter(DamageEffect::attackCoeff),
                Codec.FLOAT.optionalFieldOf("spell_coeff", 0f).forGetter(DamageEffect::spellCoeff)
        ).apply(instance, DamageEffect::new));
    }

    @Override
    public SkillEffectType<?> type() {
        return TYPE;
    }

    @Override
    public void execute(SkillEffectContext context) {
        if (!context.hasTarget()) {
            LOGGER.debug("[MirrorMoon] DamageEffect 跳过：无有效目标");
            return;
        }

        // 计算最终伤害值（Phase 1 暂不接入属性系数，直接使用 baseValue）
        float finalDamage = baseValue;
        // TODO Phase 2: finalDamage += attackPower * attackCoeff + spellPower * spellCoeff

        if (finalDamage <= 0) {
            LOGGER.debug("[MirrorMoon] DamageEffect 跳过：最终伤害 <= 0");
            return;
        }

        // 根据伤害类别选择 DamageSource
        RegistryKey<DamageType> damageTypeKey = switch (damageCategory) {
            case PHYSICAL -> SKILL_PHYSICAL;
            case SPELL -> SKILL_SPELL;
            case FIXED -> SKILL_FIXED;
        };

        DamageSource source = context.world().getDamageSources().create(damageTypeKey, context.caster());
        boolean dealt = context.target().damage(source, finalDamage);

        LOGGER.debug("[MirrorMoon] DamageEffect: target={}, category={}, damage={}, dealt={}",
                context.target().getName().getString(), damageCategory, finalDamage, dealt);
    }

    /** 类加载触发器 */
    public static void init() {
        // 类加载时 TYPE 静态字段自动注册
    }
}
