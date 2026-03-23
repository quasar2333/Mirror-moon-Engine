package com.ultimate_kevin.mirror_moon_engine.skill.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.ultimate_kevin.mirror_moon_engine.skill.attribute.CombatAttributes;
import com.ultimate_kevin.mirror_moon_engine.skill.combat.DamageCalculator;
import com.ultimate_kevin.mirror_moon_engine.skill.combat.DamageResult;
import com.ultimate_kevin.mirror_moon_engine.skill.player.ISkillPlayerDataHolder;
import com.ultimate_kevin.mirror_moon_engine.skill.player.SkillPlayerData;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 伤害效果模块 — 对目标造成伤害
 * Phase 2: 接入 DamageCalculator 分层伤害公式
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

        // 获取施法者属性
        CombatAttributes casterAttrs = getCasterAttributes(context.caster());

        // 获取目标属性（如果目标也是玩家）
        CombatAttributes targetAttrs = getTargetAttributes(context.target());

        // 通过 DamageCalculator 计算伤害
        DamageResult result;
        if (damageCategory == DamageCategory.FIXED) {
            result = DamageCalculator.calculateFixed(baseValue, targetAttrs, damageCategory.serializedName());
        } else {
            result = DamageCalculator.calculateScaling(
                    baseValue, attackCoeff, spellCoeff,
                    casterAttrs, targetAttrs, damageCategory.serializedName()
            );
        }

        if (result.finalDamage() <= 0) {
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
        boolean dealt = context.target().damage(source, result.finalDamage());

        LOGGER.debug("[MirrorMoon] DamageEffect: target={}, category={}, raw={}, final={}, crit={}, dealt={}",
                context.target().getName().getString(), damageCategory,
                result.rawDamage(), result.finalDamage(), result.wasCritical(), dealt);
    }

    /** 获取施法者战斗属性 */
    private static CombatAttributes getCasterAttributes(ServerPlayerEntity caster) {
        SkillPlayerData data = ISkillPlayerDataHolder.getOrCreate(caster);
        return data.getCombatAttributes();
    }

    /** 获取目标战斗属性（仅玩家），非玩家返回 null */
    private static CombatAttributes getTargetAttributes(LivingEntity target) {
        if (target instanceof ServerPlayerEntity serverPlayer) {
            SkillPlayerData data = ISkillPlayerDataHolder.getOrCreate(serverPlayer);
            return data.getCombatAttributes();
        }
        return null; // 非玩家目标暂无自定义属性
    }

    /** 类加载触发器 */
    public static void init() {
        // 类加载时 TYPE 静态字段自动注册
    }
}
