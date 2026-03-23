package com.ultimate_kevin.mirror_moon_engine.skill.buff;

import com.ultimate_kevin.mirror_moon_engine.skill.attribute.AttributeModifierEntry;
import com.ultimate_kevin.mirror_moon_engine.skill.attribute.ModifierOperation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Buff 定义注册表 — 存储所有可用的 BuffDefinition
 * Phase 2 采用硬编码注册 demo Buff，Phase 3 迁移为 JSON 加载
 */
public final class BuffRegistry {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");
    private static final Map<String, BuffDefinition> DEFINITIONS = new LinkedHashMap<>();

    private BuffRegistry() {}

    /** 注册一个 Buff 定义 */
    public static void register(BuffDefinition definition) {
        if (definition == null || definition.id() == null || definition.id().isBlank()) {
            LOGGER.warn("[MirrorMoon] 忽略无效的 BuffDefinition 注册");
            return;
        }
        DEFINITIONS.put(definition.id(), definition);
        LOGGER.debug("[MirrorMoon] 注册 BuffDefinition: {}", definition.id());
    }

    /** 根据 ID 获取 Buff 定义 */
    public static BuffDefinition get(String buffId) {
        return DEFINITIONS.get(buffId);
    }

    /** 获取所有注册的 Buff 定义（只读视图） */
    public static Map<String, BuffDefinition> all() {
        return Collections.unmodifiableMap(DEFINITIONS);
    }

    /** 获取所有已注册 Buff ID */
    public static java.util.Collection<String> getAllIds() {
        return DEFINITIONS.keySet();
    }

    /** 清空并重新注册（用于 reload） */
    public static void clear() {
        DEFINITIONS.clear();
    }

    /** 注册默认的 demo Buff */
    public static void registerDefaults() {
        // 燃烧 DOT — 每2秒(40tick)造成一次伤害，持续6秒(120tick)，最多3层
        register(new BuffDefinition(
                "mm:burning",
                "燃烧",
                BuffCategory.DEBUFF,
                120,   // durationTicks (6秒)
                3,     // maxStacks
                BuffStackRule.ADD_STACK,
                40,    // tickInterval (2秒)
                java.util.Set.of("magic", "debuff"),
                "",    // exclusionGroup
                0,     // priority
                List.of() // modifiers
        ));

        // 力量光环 — 增加攻击力，持续10秒
        register(new BuffDefinition(
                "mm:strength_aura",
                "力量光环",
                BuffCategory.BUFF,
                200,   // durationTicks (10秒)
                1,     // maxStacks
                BuffStackRule.REFRESH_DURATION,
                0,     // tickInterval (无周期结算)
                java.util.Set.of("magic", "buff"),
                "",
                0,
                List.of(new AttributeModifierEntry("attackPower", ModifierOperation.ADD_FLAT, 5.0f))
        ));

        // 护盾 — 吸收伤害，持续8秒
        register(new BuffDefinition(
                "mm:shield",
                "护盾",
                BuffCategory.BUFF,
                160,   // durationTicks (8秒)
                1,
                BuffStackRule.REPLACE,
                0,
                java.util.Set.of("magic"),
                "",
                0,
                List.of() // modifiers
        ));
    }
}

