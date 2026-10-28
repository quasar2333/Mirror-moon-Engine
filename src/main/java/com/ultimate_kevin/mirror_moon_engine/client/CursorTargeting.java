package com.ultimate_kevin.mirror_moon_engine.client;

import com.ultimate_kevin.mirror_moon_engine.api.Ortho;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mixin.GameRendererAccessor;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

/** One cursor selection, validated from the player's eyes before vanilla consumes it. */
public final class CursorTargeting {
    public static final double LOCK_RANGE = 32.0;
    private static final double MAX_PICK_DISTANCE = 128.0;
    private static final double RAY_EPSILON = 1.0E-4;

    private CursorTargeting() {}

    public static boolean isFacing(Minecraft client, Vec3 position) {
        if (Config.GSON.instance().controls() == ControlMode.JOYSTICK) {
            return true;
        }
        Vec3 delta = position.subtract(client.player.getEyePosition());
        return CharacterFacing.isInFront(client.player.getYRot(), delta.x, delta.z);
    }

    /** Selection can be behind the player; traditional world actions cannot. */
    public static HitResult actionHit(Minecraft client, HitResult target) {
        HitResult checked = interactionHit(client, target);
        return checked.getType() == HitResult.Type.MISS || isFacing(client, checked.getLocation())
                ? checked : miss(checked.getLocation());
    }

    /** Revalidate a captured click/menu target; never replace it with today's hover target. */
    public static HitResult interactionHit(Minecraft client, HitResult target) {
        if (client.player == null || client.level == null || client.gameMode == null || target == null) {
            return miss(Vec3.ZERO);
        }
        if (target instanceof EntityHitResult hit && (hit.getEntity().isRemoved() || !hit.getEntity().isAlive()
                || hit.getEntity().level() != client.level || hit.getEntity().isInvisibleTo(client.player))) {
            return miss(target.getLocation());
        }
        return validateFromPlayer(client, target);
    }

    public static void preparePrimaryAction(Minecraft client) {
        client.crosshairPickEntity = null;
        client.hitResult = miss(client.player.getEyePosition());
        if (!Mod.canInteract(client) || Mod.isCameraControlHeld()) {
            return;
        }
        Entity target = Mod.primaryAction.target();
        if (target != null) {
            if (target.isAlive() && !target.isRemoved() && target.level() == client.level) {
                client.hitResult = actionHit(client,
                        new EntityHitResult(target, target.getBoundingBox().getCenter()));
            }
        } else if (Mod.primaryAction.canMine() && Mod.crosshairTarget instanceof BlockHitResult block) {
            client.hitResult = actionHit(client, block);
        }
        if (client.hitResult instanceof EntityHitResult hit) {
            client.crosshairPickEntity = hit.getEntity();
        }
    }

    public static void update(Minecraft client, float tickDelta) {
        Mod.hoveredTarget = null;
        Mod.groundTarget = null;
        if (!Mod.isCameraActive(client)) {
            Mod.crosshairTarget = null;
            return;
        }
        client.crosshairPickEntity = null;
        Mod.crosshairTarget = null;
        Vec3 fallback = client.player == null ? Vec3.ZERO : client.player.getEyePosition();
        client.hitResult = miss(fallback);
        if (!Mod.canInteract(client) || Mod.isCameraControlHeld() || client.gameMode == null) {
            return;
        }
        Camera camera = client.gameRenderer.getMainCamera();
        if (!camera.isInitialized() || camera.getEntity() != client.player) {
            return;
        }
        var window = client.getWindow();
        double aspect = (double) window.getWidth() / Math.max(1, window.getHeight());
        double fov = ((GameRendererAccessor) client.gameRenderer).callGetFov(camera, tickDelta, true);
        TargetingMath.Ray ray = TargetingMath.cursorRay(client.mouseHandler.xpos(), client.mouseHandler.ypos(),
                window.getScreenWidth(), window.getScreenHeight(), aspect, fov,
                Config.GSON.instance().ortho ? Ortho.getHalfHeight() : 0.0);
        if (ray == null) {
            return;
        }
        Vector3d offset = camera.rotation().transform(ray.origin());
        Vector3d direction = camera.rotation().transform(ray.direction());
        Vec3 start = camera.getPosition().add(offset.x, offset.y, offset.z);
        Vec3 end = start.add(direction.x * MAX_PICK_DISTANCE, direction.y * MAX_PICK_DISTANCE,
                direction.z * MAX_PICK_DISTANCE);
        // MMO selection is independent of obstacles, reach and facing. Filter before picking
        // the nearest hit so an ineligible entity cannot hide an eligible one behind it.
        Mod.hoveredTarget = ProjectileUtil.getEntityHitResult(client.player, start, end, new AABB(start, end).inflate(1.0),
                entity -> WorldMouseInput.isSelectable(client, entity), start.distanceToSqr(end));
        BlockHitResult block = raycastBlocks(client, start, end);
        Mod.groundTarget = block;
        // Item use/mining still resolve the first surface; selection never replaces this ray.
        EntityHitResult entity = raycastEntities(client, start, block.getLocation(), start.distanceToSqr(block.getLocation()));
        HitResult visible = entity == null ? block : entity;
        Mod.crosshairTarget = visible;
        HitResult interaction = actionHit(client, visible);
        client.hitResult = interaction;
        if (interaction instanceof EntityHitResult hit) {
            client.crosshairPickEntity = hit.getEntity();
        }
    }

    /** Cursor ground ray also available behind a permitted nonmodal UI; no actions are dispatched. */
    public static BlockHitResult groundAtCursor(Minecraft client,float tickDelta){
        if(client.level==null||client.player==null||!Mod.isCameraActive(client))return null;
        Camera camera=client.gameRenderer.getMainCamera();if(!camera.isInitialized())return null;
        var window=client.getWindow();double aspect=(double)window.getWidth()/Math.max(1,window.getHeight());
        double fov=((GameRendererAccessor)client.gameRenderer).callGetFov(camera,tickDelta,true);
        var ray=TargetingMath.cursorRay(client.mouseHandler.xpos(),client.mouseHandler.ypos(),window.getScreenWidth(),window.getScreenHeight(),aspect,fov,
                Config.GSON.instance().ortho?Ortho.getHalfHeight():0);
        if(ray==null)return null;
        Vector3d offset=camera.rotation().transform(ray.origin()),direction=camera.rotation().transform(ray.direction());
        Vec3 start=camera.getPosition().add(offset.x,offset.y,offset.z);
        return raycastBlocks(client,start,start.add(direction.x*MAX_PICK_DISTANCE,direction.y*MAX_PICK_DISTANCE,direction.z*MAX_PICK_DISTANCE));
    }

    private static HitResult validateFromPlayer(Minecraft client, HitResult visible) {
        if (visible.getType() == HitResult.Type.MISS) {
            return visible;
        }
        Vec3 eye = client.player.getEyePosition();
        Vec3 delta = visible.getLocation().subtract(eye);
        Vec3 end = visible.getLocation().add(delta.normalize().scale(RAY_EPSILON));
        if (visible instanceof EntityHitResult selected) {
            Entity target = selected.getEntity();
            AABB bounds = target.getBoundingBox().inflate(target.getPickRadius());
            Vec3 hit = bounds.contains(eye) ? eye : bounds.clip(eye, end).orElse(null);
            double reach = client.gameMode.hasFarPickRange() ? 6.0 : 3.0;
            if (hit == null || !TargetingMath.withinReach(eye.distanceToSqr(hit), reach)) {
                return miss(visible.getLocation());
            }
            BlockHitResult obstruction = raycastBlocks(client, eye, end);
            EntityHitResult first = raycastEntities(client, eye, end,
                    Math.min(eye.distanceToSqr(end), eye.distanceToSqr(obstruction.getLocation())));
            // Never fall back to a different creature, even if it lies between the player and selection.
            return first != null && first.getEntity() == target ? first : miss(visible.getLocation());
        }
        BlockHitResult selected = (BlockHitResult) visible;
        BlockHitResult first = raycastBlocks(client, eye, end);
        if (first.getType() != HitResult.Type.BLOCK || !first.getBlockPos().equals(selected.getBlockPos())
                || !TargetingMath.withinReach(eye.distanceToSqr(first.getLocation()), client.gameMode.getPickRange())) {
            return miss(visible.getLocation());
        }
        EntityHitResult obstruction = raycastEntities(client, eye, first.getLocation(), eye.distanceToSqr(first.getLocation()));
        // The player may touch a side while the camera sees the top. Use the reachable face for placement.
        return obstruction == null ? first : miss(visible.getLocation());
    }

    private static BlockHitResult raycastBlocks(Minecraft client, Vec3 start, Vec3 end) {
        return client.level.clip(new ClipContext(start, end, ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE, client.player));
    }

    private static EntityHitResult raycastEntities(Minecraft client, Vec3 start, Vec3 end, double distanceSquared) {
        return ProjectileUtil.getEntityHitResult(client.player, start, end, new AABB(start, end).inflate(1.0),
                entity -> !entity.isSpectator() && entity.isPickable(), distanceSquared);
    }

    private static BlockHitResult miss(Vec3 position) {
        return BlockHitResult.miss(position, Direction.UP, BlockPos.containing(position));
    }
}
