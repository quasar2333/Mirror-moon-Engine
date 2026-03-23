package com.ultimate_kevin.mirror_moon_engine.skill.buff;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.ultimate_kevin.mirror_moon_engine.skill.attribute.AttributeModifierEntry;

import java.util.List;
import java.util.Set;

/**
 * Buff 数据定义 — 描述一个 Buff 的静态配置
 * 运行时实例由 {@link BuffInstance} 承载
 */
public record BuffDefinition(
        String id,
        String name,
        BuffCategory category,
        int durationTicks,
        int maxStacks,
        BuffStackRule stackRule,
        int tickInterval,
        Set<String> dispelTags,
        String exclusionGroup,
        int priority,
        List<AttributeModifierEntry> modifiers
) {

    public static final Codec<BuffDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("id").forGetter(BuffDefinition::id),
            Codec.STRING.optionalFieldOf("name", "").forGetter(BuffDefinition::name),
            Codec.STRING.optionalFieldOf("category", "BUFF").xmap(
                    s -> {
                        try { return BuffCategory.valueOf(s); }
                        catch (Exception e) { return BuffCategory.BUFF; }
                    },
                    Enum::name
            ).forGetter(BuffDefinition::category),
            Codec.INT.optionalFieldOf("duration_ticks", 200).forGetter(BuffDefinition::durationTicks),
            Codec.INT.optionalFieldOf("max_stacks", 1).forGetter(BuffDefinition::maxStacks),
            BuffStackRule.CODEC.optionalFieldOf("stack_rule", BuffStackRule.REFRESH_DURATION).forGetter(BuffDefinition::stackRule),
            Codec.INT.optionalFieldOf("tick_interval", 0).forGetter(BuffDefinition::tickInterval),
            Codec.STRING.listOf().optionalFieldOf("dispel_tags", List.of())
                    .xmap(list -> Set.copyOf(list), List::copyOf).forGetter(BuffDefinition::dispelTags),
            Codec.STRING.optionalFieldOf("exclusion_group", "").forGetter(BuffDefinition::exclusionGroup),
            Codec.INT.optionalFieldOf("priority", 0).forGetter(BuffDefinition::priority),
            AttributeModifierEntry.CODEC.listOf()
                    .optionalFieldOf("modifiers", List.of()).forGetter(BuffDefinition::modifiers)
    ).apply(instance, BuffDefinition::new));

    public BuffDefinition {
        durationTicks = Math.max(1, durationTicks);
        maxStacks = Math.max(1, maxStacks);
        tickInterval = Math.max(0, tickInterval);
        priority = Math.max(0, priority);
        dispelTags = Set.copyOf(dispelTags);
        exclusionGroup = exclusionGroup == null ? "" : exclusionGroup;
        modifiers = modifiers == null ? List.of() : List.copyOf(modifiers);
    }

    /** 是否有周期性结算（DOT/HOT） */
    public boolean hasTick() {
        return tickInterval > 0;
    }

    /** 是否属于互斥组 */
    public boolean hasExclusionGroup() {
        return !exclusionGroup.isBlank();
    }

    /** Buff 是否携带属性修改器 */
    public boolean hasModifiers() {
        return !modifiers.isEmpty();
    }

    /** 是否可以在此分类下显示于 HUD */
    public boolean isVisibleOnHud() {
        return category == BuffCategory.BUFF || category == BuffCategory.DEBUFF;
    }
}
