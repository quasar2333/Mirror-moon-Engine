package com.ultimate_kevin.mirror_moon_engine.skill.projectile;

import com.ultimate_kevin.mirror_moon_engine.skill.effect.ProjectileEffect;
import com.ultimate_kevin.mirror_moon_engine.skill.effect.SkillEffect;
import com.ultimate_kevin.mirror_moon_engine.skill.effect.SkillEffectContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 技能投射物实体 — 沿直线飞行，碰撞时执行命中效果
 * 支持自定义：速度、重力、碰撞箱、穿透实体/方块、生命周期
 */
public class SkillProjectileEntity extends ProjectileEntity {

    private static final Logger LOGGER = LoggerFactory.getLogger("MirrorMoon");

    // 同步参数
    private float gravity = 0.0f;
    private float hitboxRadius = 0.25f;
    private int pierceEntities = 0;
    private boolean canPierceBlocks = false;
    private int maxPiercedBlocks = 0;
    private int lifetimeTicks = 60;
    private String skillId = "";

    // 运行时状态
    private int age = 0;
    private int piercedEntityCount = 0;
    private int piercedBlockCount = 0;
    private final Set<Integer> hitEntities = new HashSet<>();
    private List<SkillEffect> onHitEffects = List.of();

    // DataTracker 用于客户端同步颜色等信息
    private static final TrackedData<Integer> COLOR = DataTracker.registerData(
            SkillProjectileEntity.class, TrackedDataHandlerRegistry.INTEGER);

    public SkillProjectileEntity(EntityType<? extends SkillProjectileEntity> type, World world) {
        super(type, world);
        this.noClip = false;
    }

    public SkillProjectileEntity(World world, LivingEntity owner) {
        this(SkillProjectileEntityTypes.SKILL_PROJECTILE, world);
        this.setOwner(owner);
    }

    /** 配置投射物参数 */
    public void configure(ProjectileEffect effect, String skillId) {
        this.gravity = effect.gravity();
        this.hitboxRadius = effect.hitboxRadius();
        this.pierceEntities = effect.pierceEntities();
        this.canPierceBlocks = effect.canPierceBlocks();
        this.maxPiercedBlocks = effect.maxPiercedBlocks();
        this.lifetimeTicks = effect.lifetimeTicks();
        this.onHitEffects = new ArrayList<>(effect.onHitEffects());
        this.skillId = skillId;
        this.noClip = canPierceBlocks;
    }

    @Override
    protected void initDataTracker() {
        this.dataTracker.startTracking(COLOR, 0xFFFF4444);
    }

    public int getProjectileColor() {
        return this.dataTracker.get(COLOR);
    }

    public void setProjectileColor(int color) {
        this.dataTracker.set(COLOR, color);
    }

    @Override
    public void tick() {
        super.tick();
        age++;

        // 超时移除
        if (age > lifetimeTicks) {
            discard();
            return;
        }

        Vec3d velocity = getVelocity();

        // 应用重力
        if (gravity > 0) {
            setVelocity(velocity.x, velocity.y - gravity, velocity.z);
            velocity = getVelocity();
        }

        // 碰撞检测
        if (!getWorld().isClient) {
            performCollisionCheck(velocity);
        }

        // 移动
        setPosition(getX() + velocity.x, getY() + velocity.y, getZ() + velocity.z);

        // 空气阻力（极小）
        double drag = 0.99;
        setVelocity(velocity.multiply(drag));
    }

    /** 服务端碰撞检测 */
    private void performCollisionCheck(Vec3d velocity) {
        Vec3d start = getPos();
        Vec3d end = start.add(velocity);

        // 实体碰撞
        Box searchBox = getBoundingBox().stretch(velocity).expand(hitboxRadius);
        EntityHitResult entityHit = ProjectileUtil.getEntityCollision(
                getWorld(), this, start, end, searchBox,
                entity -> canHitEntity(entity) && !hitEntities.contains(entity.getId())
        );

        if (entityHit != null) {
            onEntityHit(entityHit);
        }

        // 方块碰撞
        if (!canPierceBlocks || piercedBlockCount >= maxPiercedBlocks) {
            HitResult blockHit = getWorld().raycast(
                    new net.minecraft.world.RaycastContext(
                            start, end,
                            net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                            net.minecraft.world.RaycastContext.FluidHandling.NONE,
                            this
                    )
            );

            if (blockHit != null && blockHit.getType() == HitResult.Type.BLOCK) {
                if (canPierceBlocks && piercedBlockCount < maxPiercedBlocks) {
                    piercedBlockCount++;
                } else {
                    onBlockHit((BlockHitResult) blockHit);
                }
            }
        }
    }

    @Override
    protected void onEntityHit(EntityHitResult entityHitResult) {
        Entity hitEntity = entityHitResult.getEntity();
        if (!(hitEntity instanceof LivingEntity living)) return;
        if (hitEntities.contains(hitEntity.getId())) return;

        hitEntities.add(hitEntity.getId());

        // 执行命中效果
        Entity owner = getOwner();
        if (owner instanceof ServerPlayerEntity caster && getWorld() instanceof ServerWorld sw) {
            SkillEffectContext ctx = new SkillEffectContext(caster, living, sw, skillId);
            for (SkillEffect effect : onHitEffects) {
                try {
                    effect.execute(ctx);
                } catch (Exception e) {
                    LOGGER.error("[MirrorMoon] 投射物命中效果执行失败: skill={}", skillId, e);
                }
            }
            LOGGER.debug("[MirrorMoon] 投射物命中实体: target={}, skill={}",
                    living.getName().getString(), skillId);
        }

        // 穿透检查
        piercedEntityCount++;
        if (piercedEntityCount > pierceEntities) {
            discard();
        }
    }

    @Override
    protected void onBlockHit(BlockHitResult blockHitResult) {
        if (!canPierceBlocks || piercedBlockCount >= maxPiercedBlocks) {
            discard();
        }
    }

    /** 判断是否可以命中该实体 */
    protected boolean canHitEntity(Entity entity) {
        return entity instanceof LivingEntity
                && entity != getOwner()
                && entity.isAlive()
                && !hitEntities.contains(entity.getId());
    }

    @Override
    public boolean shouldRender(double distance) {
        return distance < 64 * 64;
    }

    // ——— NBT ———

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        gravity = nbt.getFloat("Gravity");
        hitboxRadius = nbt.getFloat("HitboxRadius");
        pierceEntities = nbt.getInt("PierceEntities");
        canPierceBlocks = nbt.getBoolean("CanPierceBlocks");
        maxPiercedBlocks = nbt.getInt("MaxPiercedBlocks");
        lifetimeTicks = nbt.getInt("LifetimeTicks");
        skillId = nbt.getString("SkillId");
        age = nbt.getInt("Age");
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putFloat("Gravity", gravity);
        nbt.putFloat("HitboxRadius", hitboxRadius);
        nbt.putInt("PierceEntities", pierceEntities);
        nbt.putBoolean("CanPierceBlocks", canPierceBlocks);
        nbt.putInt("MaxPiercedBlocks", maxPiercedBlocks);
        nbt.putInt("LifetimeTicks", lifetimeTicks);
        nbt.putString("SkillId", skillId);
        nbt.putInt("Age", age);
    }

    /** 获取碰撞箱半径（供调试渲染使用） */
    public float getHitboxRadius() {
        return hitboxRadius;
    }
}
