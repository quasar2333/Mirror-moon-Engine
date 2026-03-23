package com.ultimate_kevin.mirror_moon_engine.skill.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.ultimate_kevin.mirror_moon_engine.skill.projectile.SkillProjectileEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * 投射物效果 — 从施法者位置发射一个自定义投射物实体
 * JSON 示例:
 * {
 *   "type": "projectile",
 *   "speed": 1.5,
 *   "gravity": 0.0,
 *   "hitbox_radius": 0.25,
 *   "pierce_entities": 0,
 *   "can_pierce_blocks": false,
 *   "max_pierced_blocks": 0,
 *   "lifetime_ticks": 60,
 *   "on_hit_effects": [ { "type": "damage", ... } ]
 * }
 */
public record ProjectileEffect(
        float speed,
        float gravity,
        float hitboxRadius,
        int pierceEntities,
        boolean canPierceBlocks,
        int maxPiercedBlocks,
        int lifetimeTicks,
        List<SkillEffect> onHitEffects
) implements SkillEffect {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    public static final SkillEffectType<ProjectileEffect> TYPE =
            SkillEffectType.register("projectile", CODEC());

    private static Codec<ProjectileEffect> CODEC() {
        return RecordCodecBuilder.create(instance -> instance.group(
                Codec.FLOAT.optionalFieldOf("speed", 1.5f).forGetter(ProjectileEffect::speed),
                Codec.FLOAT.optionalFieldOf("gravity", 0.0f).forGetter(ProjectileEffect::gravity),
                Codec.FLOAT.optionalFieldOf("hitbox_radius", 0.25f).forGetter(ProjectileEffect::hitboxRadius),
                Codec.INT.optionalFieldOf("pierce_entities", 0).forGetter(ProjectileEffect::pierceEntities),
                Codec.BOOL.optionalFieldOf("can_pierce_blocks", false).forGetter(ProjectileEffect::canPierceBlocks),
                Codec.INT.optionalFieldOf("max_pierced_blocks", 0).forGetter(ProjectileEffect::maxPiercedBlocks),
                Codec.INT.optionalFieldOf("lifetime_ticks", 60).forGetter(ProjectileEffect::lifetimeTicks),
                SkillEffect.CODEC.listOf()
                        .optionalFieldOf("on_hit_effects", List.of()).forGetter(ProjectileEffect::onHitEffects)
        ).apply(instance, ProjectileEffect::new));
    }

    @Override
    public SkillEffectType<?> type() {
        return TYPE;
    }

    @Override
    public void execute(SkillEffectContext context) {
        ServerPlayerEntity caster = context.caster();
        ServerWorld world = context.world();

        // 计算发射方向
        Vec3d direction;
        if (context.hasTarget()) {
            // 有目标：朝目标方向
            LivingEntity target = context.target();
            Vec3d from = caster.getEyePos();
            Vec3d to = target.getPos().add(0, target.getHeight() / 2, 0);
            direction = to.subtract(from).normalize();
        } else {
            // 无目标：朝玩家视线方向
            direction = caster.getRotationVector();
        }

        // 创建投射物实体
        Vec3d spawnPos = caster.getEyePos().add(direction.multiply(0.5));
        SkillProjectileEntity projectile = new SkillProjectileEntity(world, caster);
        projectile.setPosition(spawnPos);
        projectile.setVelocity(direction.x * speed, direction.y * speed, direction.z * speed);

        // 设置投射物参数
        projectile.configure(this, context.skillId());

        // 生成到世界
        world.spawnEntity(projectile);

        LOGGER.debug("[MirrorMoon] 发射投射物: skill={}, speed={}, dir=({},{},{})",
                context.skillId(), speed, direction.x, direction.y, direction.z);
    }

    public static void init() {
        // 类加载触发注册
    }
}
