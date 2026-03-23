package com.ultimate_kevin.mirror_moon_engine.skill.projectile;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/**
 * 投射物实体类型注册
 */
public final class SkillProjectileEntityTypes {

    public static final EntityType<SkillProjectileEntity> SKILL_PROJECTILE =
            Registry.register(
                    Registries.ENTITY_TYPE,
                    new Identifier("mirror_moon_engine", "skill_projectile"),
                    FabricEntityTypeBuilder.<SkillProjectileEntity>create(
                                    SpawnGroup.MISC, SkillProjectileEntity::new)
                            .dimensions(EntityDimensions.fixed(0.25f, 0.25f))
                            .trackRangeChunks(4)
                            .trackedUpdateRate(20)
                            .build()
            );

    private SkillProjectileEntityTypes() {}

    /** 初始化触发类加载 → 实体类型注册 */
    public static void init() {
        // 类加载时自动注册
    }
}
