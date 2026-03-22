package com.ultimate_kevin.mirror_moon_engine.skill.targeting;

import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/**
 * 施法目标快照 — 施法瞬间采集的目标信息
 * 从客户端发送到服务端，用于服务端二次校验
 */
public record TargetSnapshot(
        int entityId,
        @Nullable Vec3d groundPos,
        SourceMode sourceMode
) {
    /** 无目标的空快照 */
    public static final TargetSnapshot EMPTY = new TargetSnapshot(-1, null, SourceMode.NONE);

    /** 目标来源模式 */
    public enum SourceMode {
        NONE,       // 无目标
        HARD_LOCK,  // 硬锁定目标
        SOFT_AIM,   // 软索敌（鼠标指向）
        GROUND      // 地面指定
    }

    /** 是否有实体目标 */
    public boolean hasEntityTarget() {
        return entityId >= 0 && sourceMode != SourceMode.NONE;
    }

    /** 是否有地面坐标 */
    public boolean hasGroundPos() {
        return groundPos != null;
    }

    /** 从硬锁定创建快照 */
    public static TargetSnapshot fromHardLock(int entityId) {
        return new TargetSnapshot(entityId, null, SourceMode.HARD_LOCK);
    }

    /** 从软索敌创建快照 */
    public static TargetSnapshot fromSoftAim(int entityId) {
        return new TargetSnapshot(entityId, null, SourceMode.SOFT_AIM);
    }

    /** 从地面坐标创建快照 */
    public static TargetSnapshot fromGround(Vec3d groundPos) {
        return new TargetSnapshot(-1, groundPos, SourceMode.GROUND);
    }
}
