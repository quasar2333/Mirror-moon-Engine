package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.api.*;
import com.ultimate_kevin.mirror_moon_engine.compat.SodiumCompat;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.google.common.collect.Lists;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.Window;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.ai.control.LookControl;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.*;
import net.minecraft.server.command.DebugCommand;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.event.BlockPositionSource;
import net.minecraft.world.gen.chunk.DebugChunkGenerator;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.ultimate_kevin.mirror_moon_engine.ClientInit;
import com.ultimate_kevin.mirror_moon_engine.compat.SpellEngineCompat;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.util.Util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Stream;

import static com.ultimate_kevin.mirror_moon_engine.mod.Mod.isInteractable;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin implements MinecraftClientAccessor {
    public boolean shouldRebuild;
    private boolean canUseItem;

@Shadow
    private int itemUseCooldown;
    private Vec3d originalLocation;
    private boolean hasClicked;

    @Override
    public boolean shouldRebuild() {
        return Mod.shouldReload || Mod.endTime > 0;
    }

    @Shadow
    @Nullable
    public ClientPlayerEntity player;
    double lookingTime;

    @Override
    public HitResult getLocation() {
        return location;
    }

    @Override
    public void setLocation(HitResult location) {
        this.location = location;
    }
    @Override
    public Vec3d getOriginalLocation() {
        return originalLocation;
    }
    @Override
    public void setOriginalLocation(Vec3d location) {
        this.originalLocation = location;
    }
    @Shadow
     abstract void doItemUse();
    
    @Shadow
    abstract boolean doAttack();
    
    @Shadow
    private int attackCooldown;
    
    @Shadow
    @Nullable
    public HitResult crosshairTarget;

    @Shadow
    @Final
    public GameOptions options;
    
    @Shadow
    @Nullable
    public ClientPlayerInteractionManager interactionManager;
    
    public boolean   isIndoors;
    public HitResult location;

    private static Vec3d movementInputToVelocity(Vec3d movementInput, float speed, float yaw) {
        double d = movementInput.lengthSquared();
        if (d < 1.0E-7) {
            return Vec3d.ZERO;
        } else {
            Vec3d vec3d = (d > 1.0 ? movementInput.normalize() : movementInput).multiply((double)speed);
            float f = MathHelper.sin(yaw * 0.017453292F);
            float g = MathHelper.cos(yaw * 0.017453292F);
            return new Vec3d(vec3d.x * (double)g - vec3d.z * (double)f, vec3d.y, vec3d.z * (double)g + vec3d.x * (double)f);
        }
    }



        @Inject(method = "tick", at = @At("HEAD"))
    public void tickXIVHEAD(CallbackInfo ci) {
        MinecraftClient client = (MinecraftClient) (Object) this;
        boolean spell = false;
        if (FabricLoader.getInstance().isModLoaded("spell_engine")) {

            spell = SpellEngineCompat.isCasting();
        }
            if(MinecraftClient.getInstance().player != null) {
                for(int i = 0; i < 9; ++i) {
                    if (this.options.hotbarKeys[i].isPressed() && MinecraftClient.getInstance().player.getInventory().selectedSlot != i) {
                        Mod.cooldownWas = 0;

                    }
                }
            }
        if (Mod.enabled && client.cameraEntity != null && client.player != null ) {

            double x = ((Mod.crosshairTarget != null ? Mod.crosshairTarget.getPos().subtract(client.cameraEntity.getPos()).getX():0));
            double y = ((Mod.crosshairTarget != null ? Mod.crosshairTarget.getPos().subtract(client.cameraEntity.getPos()).getZ():0));
            if((Mod.crosshairTarget != null && Mod.crosshairTarget.getPos().distanceTo(client.cameraEntity.getPos()) > 4.5) ||
                    (Mod.crosshairTarget != null && Mod.crosshairTarget.getPos().distanceTo(client.cameraEntity.getPos()) > 4.5)) {

                Mod.x += MinecraftClient.getInstance().getTickDelta() * 0.10 * Mod.zoom * 1.5 * new Vec3d(x, 0, y).normalize().x;
                Mod.z += MinecraftClient.getInstance().getTickDelta() * 0.10 * Mod.zoom * 1.5 * new Vec3d(x, 0, y).normalize().z;
            }
            if(Mod.crosshairTarget != null) {
                Mod.x = MathHelper.clamp(Mod.x, -Math.abs(new Vec3d(Mod.x, 0, Mod.z).normalize().getX()) * Mod.crosshairTarget.getPos().subtract(client.cameraEntity.getPos()).horizontalLength(), Math.abs(new Vec3d(Mod.x, 0, Mod.z).normalize().getX()) * Mod.crosshairTarget.getPos().subtract(client.cameraEntity.getPos()).horizontalLength());
                Mod.z = MathHelper.clamp(Mod.z, -Math.abs(new Vec3d(Mod.x, 0, Mod.z).normalize().getZ()) * Mod.crosshairTarget.getPos().subtract(client.cameraEntity.getPos()).horizontalLength(), Math.abs(new Vec3d(Mod.x, 0, Mod.z).normalize().getZ()) * Mod.crosshairTarget.getPos().subtract(client.cameraEntity.getPos()).horizontalLength());

            }
            Mod.x = MathHelper.clamp(Mod.x,-Math.abs(new Vec3d(Mod.x,0,Mod.z).normalize().getX())*Mod.zoom*1.5,Math.abs(new Vec3d(Mod.x,0,Mod.z).normalize().getX())*Mod.zoom*1.5);
            Mod.z = MathHelper.clamp(Mod.z,-Math.abs(new Vec3d(Mod.x,0,Mod.z).normalize().getZ())*Mod.zoom*1.5,Math.abs(new Vec3d(Mod.x,0,Mod.z).normalize().getZ())*Mod.zoom*1.5);

                    SodiumCompat.run();



            if(  ClientInit.clickToMove.isPressed() && Config.GSON.instance().clickToMove) {

                if (  (Mod.crosshairTarget instanceof BlockHitResult hit &&  isInteractable(hit))){
                    Hand[] var1 = Hand.values();
                    for (Hand hand : var1) {
                        var interact = client.interactionManager.interactBlock(player, hand, hit);
                        if (interact.isAccepted()) {

                            ((MinecraftClientAccessor) client).setLocation(null);
                            ((MinecraftClientAccessor) client).setOriginalLocation(null);
                            if (interact.shouldSwingHand()) {
                                itemUseCooldown = 4;

                                this.player.swingHand(hand);
                                return;

                            }
                        }
                    }

                }
                else if (   (Mod.crosshairTarget instanceof EntityHitResult hit && hit.getPos().distanceTo(player.getEyePos()) <= 4.5/2) ){
                    Hand[] var1 = Hand.values();
                    for (Hand hand : var1) {
                        var interact = client.interactionManager.interactEntity(player, hit.getEntity(), hand);

                        if (interact.isAccepted()) {

                            ((MinecraftClientAccessor) client).setLocation(null);
                            ((MinecraftClientAccessor) client).setOriginalLocation(null);
                            if (interact.shouldSwingHand()) {
                                itemUseCooldown = 4;

                                this.player.swingHand(hand);
                                return;

                            }
                        }
                    }
                    Mod.using = true;

                }
                else
                if(  Mod.crosshairTarget != null && !(Mod.crosshairTarget instanceof BlockHitResult hit &&  isInteractable(hit))) {

                    ((MinecraftClientAccessor) client).setLocation(Mod.crosshairTarget);
                    ((MinecraftClientAccessor) client).setOriginalLocation(client.player.getPos());
                }

                return;
            }
            Mod.using = false;


            boolean bool = false;
            if(!player.isFallFlying() && this.location != null && Config.GSON.instance().clickToMove){
                Vec3d vec3d2 = new Vec3d((double)this.player.sidewaysSpeed, (double)this.player.upwardSpeed, (double)this.player.forwardSpeed);


           /*     while(this.options.pickItemKey.wasPressed() || this.options.useKey.wasPressed() || this.options.attackKey.wasPressed()){
                    if(Mod.crosshairTarget != null) {
                        this.player.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES, Mod.crosshairTarget.getPos());
                    }
                    return;
                }
                if (this.options.pickItemKey.isPressed() || this.options.useKey.isPressed() || this.options.attackKey.isPressed()){
                    if(Mod.crosshairTarget != null) {

                        this.player.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES, Mod.crosshairTarget.getPos());
                    }
                    return;
                }*/

            }
            if(this.options.attackKey.wasPressed()){
                mouseCooldown = 2;
                // 强制触发攻击
                if (this.attackCooldown <= 0) {
                    this.doAttack();
                }
            }
            if ( this.options.useKey.wasPressed() ){
                mouseCooldown = 2;
                bool = true;
            }
            // Handle mouse click rotation first (higher priority)
            if (mouseCooldown > 0 && Mod.crosshairTarget != null) {
                if (player.isFallFlying()){
                    Mod.prevCrosshairTarget = Mod.crosshairTarget;
                }
                GameRenderer renderer = client.gameRenderer;
                Camera camera = renderer.getCamera();
                float tickDelta = client.getTickDelta();

                if (Mod.prevCrosshairTarget == null) {
                    Mod.prevCrosshairTarget = Mod.crosshairTarget;
                }
                Mod.prevCrosshairTarget = Mod.crosshairTarget;

                lookAt(client.player, EntityAnchorArgumentType.EntityAnchor.EYES, new Vec3d(
                        MathHelper.lerp((Math.min(10, client.world.getTime() - lookingTime + tickDelta)) / 10D, Mod.prevCrosshairTarget.getPos().getX(), Mod.crosshairTarget.getPos().getX()),
                        MathHelper.lerp((Math.min(10, client.world.getTime() - lookingTime + tickDelta)) / 10D, Mod.prevCrosshairTarget.getPos().getY(), Mod.crosshairTarget.getPos().getY()),
                        MathHelper.lerp((Math.min(10, client.world.getTime() - lookingTime + tickDelta)) / 10D, Mod.prevCrosshairTarget.getPos().getZ(), Mod.crosshairTarget.getPos().getZ())));
            }
            // Then handle WASD camera-relative movement (only when not clicking)
            else if (!player.isFallFlying() && Config.GSON.instance().cameraRelative && mouseCooldown <= 0) {
                int keyX = (this.options.leftKey.isPressed() ? -1 : 0) + (this.options.rightKey.isPressed() ? 1 : 0);
                int keyZ = (this.options.forwardKey.isPressed() ? 1 : 0) + (this.options.backKey.isPressed() ? -1 : 0);
                if (keyX != 0 || keyZ != 0) {
                    float cameraYaw = client.gameRenderer.getCamera().getYaw();
                    float relativeAngleDeg = (float) Math.toDegrees(Math.atan2(keyX, keyZ));
                    float targetYaw = MathHelper.wrapDegrees(cameraYaw + relativeAngleDeg);

                    // Smooth factor: snap on initial press, otherwise smooth follow
                    float smooth = (this.options.forwardKey.wasPressed() || this.options.backKey.wasPressed() || this.options.leftKey.wasPressed() || this.options.rightKey.wasPressed()) ? 1.0f : 0.15f;

                    rotateYawSmooth(client.player, targetYaw, smooth);
                    lookingTime = client.world.getTime();
                }
            }
            else if (false) {  // This block is now handled above
                if (      player.isFallFlying()){
                    Mod.prevCrosshairTarget = Mod.crosshairTarget;
                }
                GameRenderer renderer = client.gameRenderer;
                Camera camera = renderer.getCamera();
                float tickDelta = client.getTickDelta();

                // This is now handled in the first if block above
                if (false) {
                    // Placeholder to maintain structure



                }
            }


                /*

                double d = Mod.crosshairTarget.getPos().x - vec3d.x;
                double e = Mod.crosshairTarget.getPos().y - vec3d.y;
                double f = Mod.crosshairTarget.getPos().z - vec3d.z;
                double g = Math.sqrt(d * d + f * f);
                double d2 = Mod.prevCrosshairTarget.getPos().x - vec3d.x;
                double e2 = Mod.prevCrosshairTarget.getPos().y - vec3d.y;
                double f2 = Mod.prevCrosshairTarget.getPos().z - vec3d.z;
                double g2 = Math.sqrt(d2 * d2 + f2 * f2);
                client.player.setPitch(MathHelper.lerp(tickDelta,MathHelper.wrapDegrees((float)(-(MathHelper.atan2(e2, g2) * 57.2957763671875)))  ,MathHelper.wrapDegrees((float)(-(MathHelper.atan2(e, g) * 57.2957763671875)))  ));
                client.player.setYaw(MathHelper.lerp(tickDelta,MathHelper.wrapDegrees((float)(MathHelper.atan2(f2, d2) * 57.2957763671875) - 90.0F)  ,MathHelper.wrapDegrees((float)(MathHelper.atan2(f, d) * 57.2957763671875) - 90.0F)  ));
                client.player.setHeadYaw(MathHelper.lerp(tickDelta,MathHelper.wrapDegrees((float)(MathHelper.atan2(f2, d2) * 57.2957763671875) - 90.0F) ,MathHelper.wrapDegrees((float)(MathHelper.atan2(f, d) * 57.2957763671875) - 90.0F) ));
*/


        }
        else{

            Mod.crosshairTarget = null;
            Mod.prevCrosshairTarget = null;
        }
    }
    private  void lookAt(LivingEntity living, EntityAnchorArgumentType.EntityAnchor anchorPoint, Vec3d target) {
        lookAt(living,anchorPoint,target,false);
    }


    private  void lookAt(LivingEntity living, EntityAnchorArgumentType.EntityAnchor anchorPoint, Vec3d target, boolean bool) {
        Vec3d vec3d = anchorPoint.positionAt(living);
        double d = target.x - vec3d.x;
        double e = target.y - vec3d.y;
        double f = target.z - vec3d.z;
        double g = Math.sqrt(d * d + f * f);
        living.setPitch(MathHelper.wrapDegrees((float)(-(MathHelper.atan2(e, g) * 57.2957763671875))));
        living.setHeadYaw(MathHelper.wrapDegrees((float)(MathHelper.atan2(f, d) * 57.2957763671875) - 90.0F));
        living.prevHeadYaw = living.headYaw;
        living.setYaw(mouseCooldown  > 0 || bool ? living.headYaw : MathHelper.clampAngle(living.getYaw(), living.headYaw, (float) 70));
        living.prevYaw = (living.getYaw());
        living.bodyYaw = (living.getYaw());
        living.prevBodyYaw = (living.bodyYaw);
    }
    
    private void lookAtSmooth(LivingEntity living, EntityAnchorArgumentType.EntityAnchor anchorPoint, Vec3d target, float smoothFactor) {
        Vec3d vec3d = anchorPoint.positionAt(living);
        double d = target.x - vec3d.x;
        double e = target.y - vec3d.y;
        double f = target.z - vec3d.z;
        double g = Math.sqrt(d * d + f * f);
        
        float targetYaw = MathHelper.wrapDegrees((float)(MathHelper.atan2(f, d) * 57.2957763671875) - 90.0F);
        float currentYaw = living.getYaw();
        
        // Smooth interpolation for yaw
        float yawDiff = MathHelper.wrapDegrees(targetYaw - currentYaw);
        float newYaw = currentYaw + yawDiff * smoothFactor;
        
        living.setHeadYaw(newYaw);
        living.prevHeadYaw = living.headYaw;
        living.setYaw(newYaw);
        living.prevYaw = living.getYaw();
        living.bodyYaw = living.getYaw();
        living.prevBodyYaw = living.bodyYaw;
    }
    
    private void rotateYawSmooth(LivingEntity living, float targetYaw, float smoothFactor) {
        float currentYaw = living.getYaw();
        float clamped = MathHelper.clamp(smoothFactor, 0.0f, 1.0f);
        float newYaw = MathHelper.lerpAngleDegrees(clamped, currentYaw, targetYaw);
        living.setHeadYaw(newYaw);
        living.prevHeadYaw = living.headYaw;
        living.setYaw(newYaw);
        living.prevYaw = living.getYaw();
        living.bodyYaw = living.getYaw();
        living.prevBodyYaw = living.bodyYaw;
    }
    private static <T, C> T raycast(Vec3d start, Vec3d end, C context, BiFunction<C, BlockPos, T> blockHitFactory, Function<C, T> missFactory) {
        if (start.equals(end)) {
            return missFactory.apply(context);
        } else {
            double d = MathHelper.lerp(-1.0E-7, end.x, start.x);
            double e = MathHelper.lerp(-1.0E-7, end.y, start.y);
            double f = MathHelper.lerp(-1.0E-7, end.z, start.z);
            double g = MathHelper.lerp(-1.0E-7, start.x, end.x);
            double h = MathHelper.lerp(-1.0E-7, start.y, end.y);
            double i = MathHelper.lerp(-1.0E-7, start.z, end.z);
            int j = MathHelper.floor(g);
            int k = MathHelper.floor(h);
            int l = MathHelper.floor(i);
            BlockPos.Mutable mutable = new BlockPos.Mutable(j, k, l);
            T object = blockHitFactory.apply(context, mutable);
            if (object != null) {
                return object;
            } else {
                double m = d - g;
                double n = e - h;
                double o = f - i;
                int p = MathHelper.sign(m);
                int q = MathHelper.sign(n);
                int r = MathHelper.sign(o);
                double s = p == 0 ? Double.MAX_VALUE : (double)p / m;
                double t = q == 0 ? Double.MAX_VALUE : (double)q / n;
                double u = r == 0 ? Double.MAX_VALUE : (double)r / o;
                double v = s * (p > 0 ? 1.0 - MathHelper.fractionalPart(g) : MathHelper.fractionalPart(g));
                double w = t * (q > 0 ? 1.0 - MathHelper.fractionalPart(h) : MathHelper.fractionalPart(h));
                double x = u * (r > 0 ? 1.0 - MathHelper.fractionalPart(i) : MathHelper.fractionalPart(i));

                Object object2;
                do {
                    if (!(v <= 1.0) && !(w <= 1.0) && !(x <= 1.0)) {
                        return missFactory.apply(context);
                    }

                    if (v < w) {
                        if (v < x) {
                            j += p;
                            v += s;
                        } else {
                            l += r;
                            x += u;
                        }
                    } else if (w < x) {
                        k += q;
                        w += t;
                    } else {
                        l += r;
                        x += u;
                    }

                    object2 = blockHitFactory.apply(context, mutable.set(j, k, l));
                } while(object2 == null);

                return (T) object2;
            }
        }
    }
    public boolean first = false;

    @Inject(method = "tick", at = @At("TAIL"))
    public void tickXIV(CallbackInfo ci) {
        MinecraftClient client =  (MinecraftClient)  (Object) this;
        if (this.player == null) {
            return;
        }

        // For some reason, KeyBinding#wasPressed doesn't work here, so I'm using KeyBinding#isPressed, which doesn't
        // seem to break anything.
        //if (ClientInit.getInstance().getKeyBinding().wasPressed() || (this.options.togglePerspectiveKey.wasPressed
        // () && mod.isEnabled())) {
        if(Mod.enabled && client.worldRenderer != null ){
            ((WorldRendererAccessor)client.worldRenderer).chunks().forEach(builtChunk -> {{
                builtChunk.scheduleRebuild(true);
            }});
        }

        if (Config.GSON.instance().force || (Config.GSON.instance().onStartup && !first) ||ClientInit.toggleBinding.wasPressed() || (
                this.options.togglePerspectiveKey.isPressed() && Mod.enabled
        )) {
            if (!Config.GSON.instance().force && Mod.enabled) {
                Mod.enabled = false;

                options.setPerspective(Mod.lastPerspective);
                Util.debug("Disabled Minecraft XIV");
                if(client.currentScreen == null) {
                    InputUtil.setCursorParameters(client.getWindow().getHandle(), GLFW.GLFW_CURSOR_DISABLED,client.mouse.getX(), client.mouse.getY());

                }
                client.mouse.lockCursor();

            } else
                if(!Mod.enabled && client.world != null && client.player != null) {
                    if (Config.GSON.instance().onStartup) {
                        first = true;
                    }
                    Mod.enabled = true;

                    Mod.lastPerspective = this.options.getPerspective();
                    this.options.setPerspective(Perspective.THIRD_PERSON_BACK);
                    if (Mod.lastPerspective == Perspective.THIRD_PERSON_FRONT) {
                        Mod.yaw = ((180 + this.player.getYaw() + 180) % 360) - 180;
                        Mod.pitch = -this.player.getPitch();
                    } else {
                        Mod.yaw = this.player.getYaw();
                        Mod.pitch = this.player.getPitch();
                    }
                    Util.debug("Enabled Minecraft XIV");
                    client.mouse.lockCursor();

                    InputUtil.setCursorParameters(client.getWindow().getHandle(), GLFW.GLFW_CURSOR_NORMAL, client.mouse.getX(), client.mouse.getY());
                }

        }

        if (ClientInit.zoomInBinding.wasPressed()) {
            if (Mod.enabled) {
                Mod.zoom = MathHelper.clamp(Mod.zoom - 0.2f, 0.5F/MathHelper.clamp(Config.GSON.instance().zoomFactor,1F,1.5F),8);
            }
        }

        if (ClientInit.zoomOutBinding.wasPressed()) {
            if (Mod.enabled) {
                Mod.zoom = MathHelper.clamp(Mod.zoom + 0.2f,0.5F/MathHelper.clamp(Config.GSON.instance().zoomFactor,1F,1.5F), 8.0F);
            }
        }

        if (Mod.lockOnTarget != null && !Mod.lockOnTarget.isAlive()) {
            Mod.lockOnTarget = null;
        }
        boolean bool = false;
        boolean spell = false;
        if (FabricLoader.getInstance().isModLoaded("spell_engine")) {

            spell = SpellEngineCompat.isCasting();
        }

        if(client.player != null && Mod.enabled) {
            // Auto-lock on cursor entity when autoLock is pressed
            if (ClientInit.autoLock != null && ClientInit.autoLock.wasPressed()) {
                if (Mod.crosshairTarget instanceof EntityHitResult ehr) {
                    Mod.lockOnTarget = ehr.getEntity();
                }
            }
            // Clear lock when user holds the existing lock-off key
            if (ClientInit.lockOn != null && ClientInit.lockOn.isPressed()) {
                Mod.lockOnTarget = null;
            }
            if (this.options.attackKey.wasPressed()) {
                mouseCooldown = 2;
                // 强制触发攻击
                if (this.attackCooldown <= 0) {
                    this.doAttack();
                }
            }
            if (this.options.useKey.wasPressed()) {
                mouseCooldown = 2;
                bool = true;
            }
            if((originalLocation != null && location != null && !(this.location instanceof EntityHitResult entityHitResult) && this.player.squaredDistanceTo(originalLocation) >= this.originalLocation.squaredDistanceTo(location.getPos())-0.5) || this.player.input.pressingBack ||
                    this.player.input.pressingRight ||
                    this.player.input.pressingLeft||
                    this.player.input.pressingForward){

                    this.location = null;
                    this.originalLocation = null;

            }
            else{
                if(originalLocation != null && location != null && this.location instanceof EntityHitResult entityHitResult) {
                    this.location = new EntityHitResult(entityHitResult.getEntity(),entityHitResult.getEntity().getPos());
                    this.originalLocation = this.player.getPos();

                }
            }

            // Handle lock-on target first (highest priority)
            if (Mod.lockOnTarget != null && !player.isFallFlying()) {
                lookAt(client.player, EntityAnchorArgumentType.EntityAnchor.EYES, Mod.lockOnTarget.getEyePos(), true);
            }
            // Handle mouse click rotation (second priority)
            else if (mouseCooldown > 0 && Mod.crosshairTarget != null) {
                GameRenderer renderer = client.gameRenderer;
                Camera camera = renderer.getCamera();
                float tickDelta = client.getTickDelta();
                
                if (player.isFallFlying()){
                    Mod.prevCrosshairTarget = Mod.crosshairTarget;
                }
                if (Mod.prevCrosshairTarget == null) {
                    Mod.prevCrosshairTarget = Mod.crosshairTarget;
                }
                Mod.prevCrosshairTarget = Mod.crosshairTarget;

                if (!player.isFallFlying()) {
                    lookAt(client.player, EntityAnchorArgumentType.EntityAnchor.EYES, new Vec3d(
                            MathHelper.lerp((Math.min(10, client.world.getTime() - lookingTime + tickDelta)) / 10D, Mod.prevCrosshairTarget.getPos().getX(), Mod.crosshairTarget.getPos().getX()),
                            MathHelper.lerp((Math.min(10, client.world.getTime() - lookingTime + tickDelta)) / 10D, Mod.prevCrosshairTarget.getPos().getY(), Mod.crosshairTarget.getPos().getY()),
                            MathHelper.lerp((Math.min(10, client.world.getTime() - lookingTime + tickDelta)) / 10D, Mod.prevCrosshairTarget.getPos().getZ(), Mod.crosshairTarget.getPos().getZ())));
                }
            }
            // Then handle WASD camera-relative movement (only when not clicking)
            else if (!player.isFallFlying() && Config.GSON.instance().cameraRelative && mouseCooldown <= 0) {
                int keyX = (this.options.leftKey.isPressed() ? -1 : 0) + (this.options.rightKey.isPressed() ? 1 : 0);
                int keyZ = (this.options.forwardKey.isPressed() ? 1 : 0) + (this.options.backKey.isPressed() ? -1 : 0);
                if (keyX != 0 || keyZ != 0) {
                    float cameraYaw = client.gameRenderer.getCamera().getYaw();
                    float relativeAngleDeg = (float) Math.toDegrees(Math.atan2(keyX, keyZ));
                    float targetYaw = MathHelper.wrapDegrees(cameraYaw + relativeAngleDeg);

                    float smooth = (this.options.forwardKey.wasPressed() || this.options.backKey.wasPressed() || this.options.leftKey.wasPressed() || this.options.rightKey.wasPressed()) ? 1.0f : 0.15f;
                    rotateYawSmooth(client.player, targetYaw, smooth);
                    lookingTime = client.world.getTime();
                    Mod.prevCrosshairTarget = Mod.crosshairTarget;
                }
            }

        }

        Mod.cooldownWas++;
        mouseCooldown--;
        if(MinecraftClient.getInstance().world != null && MinecraftClient.getInstance().world.getTime()-Mod.dirtyTime > 20) {
            Mod.dirty = false;
        }
        if(Mod.shouldReload){
           Mod.endTime = 20;
        }
        else{
            if(Mod.endTime >= 0) {
                Mod.endTime--;
            }
        }
        
        // 强制确保攻击键按下时总是触发攻击
        if (Mod.enabled && this.options.attackKey.isPressed() && this.attackCooldown <= 0) {
            if (Mod.crosshairTarget != null) {
                client.crosshairTarget = Mod.crosshairTarget;
            }
            this.doAttack();
        }
    }

    @Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
    public void hasOutlineXIV(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (Mod.enabled) {
            // Always outline the locked target
            if (Mod.lockOnTarget != null && entity.equals(Mod.lockOnTarget)) {
                cir.setReturnValue(true);
                return;
            }
            // Otherwise outline the current hovered entity (unless the unlock key is held)
            if (Mod.crosshairTarget instanceof EntityHitResult hitResult) {
                if (entity.equals(hitResult.getEntity()) && (ClientInit.lockOn == null || !ClientInit.lockOn.isPressed())) {
                    cir.setReturnValue(true);
                    return;
                }
            }
        }
        if(Mod.enabled && player != null && entity == player ){


            if(  player.getWorld().raycast(new RaycastContext(
                    MinecraftClient.getInstance().gameRenderer.getCamera().getPos(),
                    entity.getEyePos(),
                    RaycastContext.ShapeType.VISUAL,
                    RaycastContext.FluidHandling.NONE,
                    player
            )).getType() == HitResult.Type.BLOCK) {

            }
            else{

            }

        }

    }
    private int mouseCooldown = 0;



    public int getMouseCooldown() {
        return mouseCooldown;
    }

    public int setMouseCooldown(int cooldown) {
        this.mouseCooldown = cooldown;
        return this.mouseCooldown;
    }
    
    @Inject(method = "handleInputEvents", at = @At("HEAD"))
    public void handleInputEventsXIV(CallbackInfo ci) {
        MinecraftClient client = (MinecraftClient) (Object) this;
        if (Mod.enabled && this.player != null) {
            // 确保攻击键被处理
            while (this.options.attackKey.wasPressed()) {
                if (Mod.crosshairTarget != null) {
                    this.crosshairTarget = Mod.crosshairTarget;
                }
                if (this.attackCooldown <= 0) {
                    this.doAttack();
                    // 确保手臂挥动
                    if (this.crosshairTarget != null && this.crosshairTarget.getType() != HitResult.Type.MISS) {
                        this.player.swingHand(Hand.MAIN_HAND);
                    }
                }
            }
        }
    }
}