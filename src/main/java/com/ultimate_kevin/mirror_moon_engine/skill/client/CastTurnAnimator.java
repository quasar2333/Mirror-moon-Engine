package com.ultimate_kevin.mirror_moon_engine.skill.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;

/**
 * 施法转身动画控制器
 * 施法瞬间平滑转向锁定目标，然后平滑回到原始朝向
 *
 * 状态机：IDLE → TURNING_TO → HOLDING → TURNING_BACK → IDLE
 */
@Environment(EnvType.CLIENT)
public final class CastTurnAnimator {

    private static final CastTurnAnimator INSTANCE = new CastTurnAnimator();

    /** 转向目标耗时（tick） */
    private static final int TURN_TO_TICKS = 3;
    /** 朝向目标保持时间（tick） */
    private static final int HOLD_TICKS = 2;
    /** 回转原位耗时（tick） */
    private static final int TURN_BACK_TICKS = 5;

    private enum Phase { IDLE, TURNING_TO, HOLDING, TURNING_BACK }

    private Phase phase = Phase.IDLE;
    private int ticksInPhase = 0;
    private int phaseDuration = 0;

    // 动画关键帧
    private float originalYaw = 0f;
    private float originalPitch = 0f;
    private float originalHeadYaw = 0f;
    private float originalBodyYaw = 0f;
    private float targetYaw = 0f;
    private float targetPitch = 0f;

    private CastTurnAnimator() {
    }

    public static CastTurnAnimator getInstance() {
        return INSTANCE;
    }

    /** 是否正在进行转身动画 */
    public boolean isAnimating() {
        return phase != Phase.IDLE;
    }

    /**
     * 触发施法转身动画
     * @param targetEntityId 锁定目标的实体 ID
     */
    public void triggerCastTurn(int targetEntityId) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;

        Entity target = client.world.getEntityById(targetEntityId);
        if (target == null || !target.isAlive()) return;

        // 记录当前朝向
        originalYaw = client.player.getYaw();
        originalPitch = client.player.getPitch();
        originalHeadYaw = client.player.headYaw;
        originalBodyYaw = client.player.bodyYaw;

        // 计算目标朝向
        double dx = target.getX() - client.player.getX();
        double dy = target.getEyeY() - client.player.getEyeY();
        double dz = target.getZ() - client.player.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        targetYaw = MathHelper.wrapDegrees((float) (MathHelper.atan2(dz, dx) * 57.2957763671875) - 90.0f);
        targetPitch = MathHelper.wrapDegrees((float) (-(MathHelper.atan2(dy, dist) * 57.2957763671875)));

        // 进入转向阶段
        phase = Phase.TURNING_TO;
        ticksInPhase = 0;
        phaseDuration = TURN_TO_TICKS;
    }

    /** 每帧调用，驱动动画状态机 */
    public void tick() {
        if (phase == Phase.IDLE) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            reset();
            return;
        }

        ticksInPhase++;
        float progress = Math.min(1.0f, (float) ticksInPhase / phaseDuration);
        // 缓动函数：ease-in-out
        float eased = easeInOut(progress);

        switch (phase) {
            case TURNING_TO -> {
                // 从原始朝向 → 目标朝向
                applyRotation(client, originalYaw, originalPitch, targetYaw, targetPitch, eased);
                if (ticksInPhase >= phaseDuration) {
                    phase = Phase.HOLDING;
                    ticksInPhase = 0;
                    phaseDuration = HOLD_TICKS;
                }
            }
            case HOLDING -> {
                // 保持朝向目标
                applyRotation(client, targetYaw, targetPitch, targetYaw, targetPitch, 1.0f);
                if (ticksInPhase >= phaseDuration) {
                    phase = Phase.TURNING_BACK;
                    ticksInPhase = 0;
                    phaseDuration = TURN_BACK_TICKS;
                }
            }
            case TURNING_BACK -> {
                // 从目标朝向 → 原始朝向
                applyRotation(client, targetYaw, targetPitch, originalYaw, originalPitch, eased);
                if (ticksInPhase >= phaseDuration) {
                    reset();
                }
            }
        }
    }

    /** 应用插值后的旋转 */
    private void applyRotation(MinecraftClient client, float fromYaw, float fromPitch,
                                float toYaw, float toPitch, float t) {
        float yaw = MathHelper.lerpAngleDegrees(t, fromYaw, toYaw);
        float pitch = MathHelper.lerp(t, fromPitch, toPitch);

        client.player.setYaw(yaw);
        client.player.setPitch(pitch);
        client.player.setHeadYaw(yaw);
        client.player.prevHeadYaw = yaw;
        client.player.bodyYaw = yaw;
        client.player.prevBodyYaw = yaw;
        client.player.prevYaw = yaw;
    }

    /** 缓动函数 ease-in-out */
    private float easeInOut(float t) {
        return t < 0.5f ? 2 * t * t : 1 - (float) Math.pow(-2 * t + 2, 2) / 2;
    }

    /** 重置到 IDLE */
    public void reset() {
        phase = Phase.IDLE;
        ticksInPhase = 0;
        phaseDuration = 0;
    }
}
