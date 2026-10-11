package com.ultimate_kevin.mirror_moon_engine.client;

import com.ultimate_kevin.mirror_moon_engine.config.Config;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The character has one facing; camera orbit and target selection do not own it. */
public final class CharacterFacing {
    public static final float ATTACK_HALF_ANGLE = 60.0F;

    private CharacterFacing() {}

    public static void faceMovement(LivingEntity player, float referenceYaw, int sideways, int forward) {
        if (sideways == 0 && forward == 0) {
            return;
        }
        float yaw = movementYaw(referenceYaw, sideways, forward);
        turnTowards(player, yaw);
    }

    public static float movementYaw(float referenceYaw, int sideways, int forward) {
        return referenceYaw - (float) Math.toDegrees(Math.atan2(sideways, forward));
    }

    public static void faceCamera(LivingEntity player, float cameraYaw) {
        turnTowards(player, cameraYaw);
    }

    private static void turnTowards(LivingEntity player, float yaw) {
        float speed = Config.GSON.instance().characterTurnSpeed();
        player.setYRot(smoothYaw(player.getYRot(), yaw, speed));
        player.setXRot(Mth.lerp(speed, player.getXRot(), 0.0F));
        alignModel(player);
    }

    public static float smoothYaw(float current, float target, float speed) {
        float delta = Mth.wrapDegrees(target - current);
        return current + (Math.abs(delta) < 0.05F ? delta : delta * speed);
    }

    public static boolean isInFront(float yaw, double deltaX, double deltaZ) {
        if (deltaX * deltaX + deltaZ * deltaZ < 1.0E-8) {
            return true;
        }
        float targetYaw = (float) Math.toDegrees(Math.atan2(deltaZ, deltaX)) - 90.0F;
        return Math.abs(Mth.wrapDegrees(targetYaw - yaw)) <= ATTACK_HALF_ANGLE;
    }

    /** Called by an actual action, never by hovering or selecting a creature. */
    public static void faceAction(LivingEntity player, Vec3 target) {
        if (Config.GSON.instance().controls() == ControlMode.TRADITIONAL) {
            return; // Traditional actions use the facing the player chose, including ranged items.
        }
        Vec3 delta = target.subtract(player.getEyePosition());
        if (delta.lengthSqr() < 1.0E-8) {
            return;
        }
        float yaw = (float) Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0F;
        player.setYRot(player.getYRot() + Mth.wrapDegrees(yaw - player.getYRot()));
        player.setXRot((float) -Math.toDegrees(Math.atan2(delta.y, delta.horizontalDistance())));
        alignModel(player);
    }

    public static void alignModel(LivingEntity player) {
        if (Config.GSON.instance().controls() == ControlMode.TRADITIONAL) {
            // Preserve vanilla's independent torso/limb animation while strafing. Its body yaw
            // is visual only: steering and attack facing still use the player's actual yaw.
            return;
        }
        player.setYBodyRot(player.getYRot());
        player.setYHeadRot(player.yBodyRot);
        // Matching both endpoints prevents a twisting neck during render interpolation.
        player.yRotO=player.getYRot()-Mth.wrapDegrees(player.getYRot()-player.yRotO);
        player.yBodyRotO = player.yRotO;
        player.yHeadRotO = player.yBodyRotO;
    }
}
