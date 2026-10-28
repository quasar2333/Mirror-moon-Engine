package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import java.util.UUID;

/** Original target art and verified two-layer size/mask profile on the actual selected entity. */
public final class Jx3TargetMarkers {
    private static final String BRACKETS = "world/target_brackets";
    private static long renderedFrames;
    private static UUID renderedTarget;
    private static UUID animatedTarget;
    private static double selectedAt;
    private Jx3TargetMarkers() {}

    public static boolean ready() { return Jx3UiSkin.hudReady() && Jx3UiSkin.has(BRACKETS); }
    public static long renderedFrames() { return renderedFrames; }
    public static UUID renderedTarget() { return renderedTarget; }

    /** Rendering follows the same selected entity used by the existing skill packets. */
    public static LivingEntity selectedTarget(Minecraft mc) {
        if (!RpgClient.ready || mc.level == null || mc.player == null || mc.options.hideGui
                || !(Mod.lockOnTarget instanceof LivingEntity target) || target == mc.player || !target.isAlive()
                || target.isRemoved() || target.level() != mc.level || mc.level.getEntity(target.getId()) != target
                || mc.player.distanceToSqr(target) >= 64 * 64) return null;
        return target;
    }

    public static void render(RenderLevelStageEvent event) {
        Jx3FacingRenderer.render(event);
        renderedTarget = null;
        var mc = Minecraft.getInstance();
        var target = selectedTarget(mc);
        if (!ready() || target == null) {animatedTarget=null;return;}
        if (!(target instanceof net.minecraft.world.entity.player.Player ? HudSettings.get().targetMarkerPlayer : HudSettings.get().targetMarkerNpc)) {
            animatedTarget = null;
            return;
        }
        double time=mc.level.getGameTime()+event.getPartialTick();
        if(!target.getUUID().equals(animatedTarget)){animatedTarget=target.getUUID();selectedAt=time;}
        var sprite = Jx3UiSkin.sprite(BRACKETS);
        var camera = event.getCamera();
        var pose = event.getPoseStack();
        double x = Mth.lerp(event.getPartialTick(), target.xOld, target.getX()) - camera.getPosition().x;
        double y = Mth.lerp(event.getPartialTick(), target.yOld, target.getY()) + target.getBbHeight() * .5 - camera.getPosition().y;
        double z = Mth.lerp(event.getPartialTick(), target.zOld, target.getZ()) - camera.getPosition().z;
        // Preserve the original square aspect and attach to actual entity bounds.
        // This scale is a Minecraft attachment rule, not a claimed native PSS scale.
        float half = Math.max(.45f, Math.max(target.getBbHeight() * .55f, target.getBbWidth() * .7f));
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(camera.rotation());
        var buffers = mc.renderBuffers().bufferSource();
        if(Jx3SelectionRenderer.ready()){
            Jx3SelectionRenderer.draw(pose,buffers,sprite,half,(time-selectedAt)/20);
            pose.popPose();renderedTarget=target.getUUID();renderedFrames++;return;
        }
        // The entity-emissive shader still applies directional diffuse lighting.
        // A full-bright text quad keeps the source bitmap's colours independent
        // of the camera/light direction, while retaining normal world depth.
        var type = RenderType.text(new ResourceLocation(sprite.texture));
        var vertices = buffers.getBuffer(type);
        float u0 = sprite.u / (float) sprite.textureWidth, v0 = sprite.v / (float) sprite.textureHeight;
        float u1 = (sprite.u + sprite.width) / (float) sprite.textureWidth, v1 = (sprite.v + sprite.height) / (float) sprite.textureHeight;
        // Camera-local +Z points away from the viewer. The depth-tested text
        // render type culls back faces, so this quad must face camera-local -Z.
        vertex(pose, vertices, -half, -half, u1, v1);
        vertex(pose, vertices, -half, half, u1, v0);
        vertex(pose, vertices, half, half, u0, v0);
        vertex(pose, vertices, half, -half, u0, v1);
        buffers.endBatch(type);
        pose.popPose();
        renderedTarget = target.getUUID();
        renderedFrames++;
    }

    private static void vertex(PoseStack pose, VertexConsumer vertices, float x, float y, float u, float v) {
        vertices.vertex(pose.last().pose(), x, y, 0).color(255, 255, 255, 255).uv(u, v)
                .uv2(15728880).endVertex();
    }
}
