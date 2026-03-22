package com.ultimate_kevin.mirror_moon_engine.skill.targeting;

import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/**
 * 客户端目标上下文聚合器 — 收束所有目标相关状态
 * 统一管理硬锁定、软索敌、地面预览三种目标来源
 */
@Environment(EnvType.CLIENT)
public final class TargetingContext {

    private static final TargetingContext INSTANCE = new TargetingContext();

    // 硬锁定
    private int hardLockEntityId = -1;
    private HardLockState hardLockState = HardLockState.NONE;

    // 软索敌
    private int softCandidateEntityId = -1;

    // 地面预览
    @Nullable
    private Vec3d groundPreview = null;

    private TargetingContext() {
    }

    public static TargetingContext getInstance() {
        return INSTANCE;
    }

    /** 硬锁定状态 */
    public enum HardLockState {
        NONE,    // 无锁定
        ACTIVE,  // 锁定中
        LOST     // 目标丢失（死亡/超距）
    }

    // ——— 硬锁定 ———

    /** 设置硬锁定目标 */
    public void setHardLock(Entity entity) {
        if (entity != null && entity.isAlive()) {
            hardLockEntityId = entity.getId();
            hardLockState = HardLockState.ACTIVE;
            // 同步到 Mod.lockOnTarget（保持向后兼容）
            Mod.lockOnTarget = entity;
        }
    }

    /** 清除硬锁定 */
    public void clearHardLock() {
        hardLockEntityId = -1;
        hardLockState = HardLockState.NONE;
        Mod.lockOnTarget = null;
    }

    /** 获取硬锁定实体 ID（无锁定返回 -1） */
    public int getHardLockEntityId() {
        return hardLockState == HardLockState.ACTIVE ? hardLockEntityId : -1;
    }

    /** 获取硬锁定状态 */
    public HardLockState getHardLockState() {
        return hardLockState;
    }

    /** 获取硬锁定的实体引用 */
    @Nullable
    public Entity getHardLockEntity() {
        if (hardLockState != HardLockState.ACTIVE || hardLockEntityId < 0) return null;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) return null;
        return client.world.getEntityById(hardLockEntityId);
    }

    // ——— 软索敌 ———

    /** 获取软索敌候选实体 ID */
    public int getSoftCandidateEntityId() {
        return softCandidateEntityId;
    }

    // ——— 地面预览 ———

    @Nullable
    public Vec3d getGroundPreview() {
        return groundPreview;
    }

    // ——— 每帧更新 ———

    /** 每帧从 Mod 静态状态同步目标信息 */
    public void update() {
        // 同步硬锁定状态（从 Mod.lockOnTarget 读取，保持向后兼容）
        Entity lockTarget = Mod.lockOnTarget;
        if (lockTarget != null) {
            if (lockTarget.isAlive()) {
                hardLockEntityId = lockTarget.getId();
                hardLockState = HardLockState.ACTIVE;
            } else {
                // 目标死亡 → 断锁
                hardLockEntityId = -1;
                hardLockState = HardLockState.LOST;
                Mod.lockOnTarget = null;
            }
        } else if (hardLockState == HardLockState.ACTIVE) {
            hardLockState = HardLockState.LOST;
            hardLockEntityId = -1;
        }

        // 超距断锁
        if (hardLockState == HardLockState.ACTIVE) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player != null) {
                Entity locked = getHardLockEntity();
                if (locked != null && client.player.distanceTo(locked) > 32.0) {
                    clearHardLock();
                }
            }
        }

        // 软索敌：鼠标指向的实体
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.crosshairTarget instanceof EntityHitResult ehr) {
            Entity aimed = ehr.getEntity();
            if (aimed instanceof LivingEntity && aimed.isAlive()) {
                softCandidateEntityId = aimed.getId();
            } else {
                softCandidateEntityId = -1;
            }
        } else {
            softCandidateEntityId = -1;
        }

        // 地面预览（暂不实现，Phase 2）
        groundPreview = null;
    }

    /** 采集施法目标快照 */
    public TargetSnapshot captureSnapshot() {
        // 优先硬锁定
        if (hardLockState == HardLockState.ACTIVE && hardLockEntityId >= 0) {
            return TargetSnapshot.fromHardLock(hardLockEntityId);
        }
        // 其次软索敌
        if (softCandidateEntityId >= 0) {
            return TargetSnapshot.fromSoftAim(softCandidateEntityId);
        }
        // 无目标
        return TargetSnapshot.EMPTY;
    }

    /** 重置（断开连接时调用） */
    public void reset() {
        hardLockEntityId = -1;
        hardLockState = HardLockState.NONE;
        softCandidateEntityId = -1;
        groundPreview = null;
    }
}
