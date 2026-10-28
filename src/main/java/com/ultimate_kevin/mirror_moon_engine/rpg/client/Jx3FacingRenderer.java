package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3FacingProfile;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ParticleMaterials;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3StaticMesh;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.UiSkinDefinition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.opengl.GL11;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Original four mesh/texture layers with source UV transforms and scrolling.
 * The compositing adapter does not claim to reproduce unavailable native FX
 * formulas (alpha strengthening, distortion, edge blur) or emitter scheduling.
 */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = MirrorMoonEngine.MOD_ID,
        bus = net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class Jx3FacingRenderer extends RenderType {
    private static final String PROFILE = "source/a2e9304d7574bfb9";
    private static final int[] CORNERS = {0, 2, 1, 1};
    private static final Map<String, RenderType> TYPES = new HashMap<>();
    private static ShaderInstance shader;
    private static UUID renderedTarget, animatedTarget;
    private static double selectedAt;
    private static long renderedFrames, renderedLayers;
    private static float lastScrollingV;
    private static int lastDrawnLayers;
    private static int renderedAngle;
    private static boolean renderedHollow;
    private static final TransparencyStateShard ALPHA = new TransparencyStateShard("jx3_facing_alpha", () -> {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
    }, () -> { RenderSystem.disableBlend(); RenderSystem.defaultBlendFunc(); });
    private Jx3FacingRenderer() { super("jx3_facing", DefaultVertexFormat.POSITION_COLOR_TEX, VertexFormat.Mode.QUADS, 4096, false, true, () -> {}, () -> {}); }

    @SubscribeEvent public static void register(RegisterShadersEvent event) throws java.io.IOException {
        TYPES.clear();
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                new ResourceLocation(MirrorMoonEngine.MOD_ID, "jx3_facing_layer"), DefaultVertexFormat.POSITION_COLOR_TEX), value -> shader = value);
    }
    public static boolean ready() {
        var settings = HudSettings.get();
        return Jx3UiSkin.hudReady() && shader != null && variantReady(settings.targetFacingAngle, settings.targetFacingHollow);
    }
    static boolean variantReady(int angle, boolean hollow) {
        var profiles = Jx3UiSkin.facingLayers(angle, hollow);
        var materials = materials(angle, hollow);
        return profiles.size() == 4 && materials.size() == 4 && Jx3UiSkin.mesh("selection/arrow") != null
                && Jx3UiSkin.facingLayers(60).size() == 4 && materials.stream().allMatch(material -> {
                    String color = texture(material, "颜色贴图"), mask = texture(material, "通道贴图");
                    return Jx3UiSkin.has(color) && (mask.isEmpty() || Jx3UiSkin.has(mask));
                });
    }
    private static List<Jx3ParticleMaterials.Material> materials(int angle, boolean hollow) {
        var current = Jx3UiSkin.particleMaterials("target/facing/" + (hollow ? "hollow/" : "") + angle);
        return current.isEmpty() && !hollow && angle == 60 ? Jx3UiSkin.particleMaterials(PROFILE) : current;
    }
    static boolean allLayersReady() { return ready(); }
    static boolean renderedHollow() { return renderedHollow; }
    static int renderedAngle() { return renderedAngle; }
    static UUID renderedTarget() { return renderedTarget; }
    static long renderedFrames() { return renderedFrames; }
    static long renderedLayers() { return renderedLayers; }
    static float lastScrollingV() { return lastScrollingV; }
    static int lastDrawnLayers() { return lastDrawnLayers; }
    private static List<Float> parameter(Jx3ParticleMaterials.Material material, String name, List<Float> fallback) {
        return material.parameters.stream().filter(p -> p.name().equals(name) && !p.values().isEmpty())
                .map(Jx3ParticleMaterials.Parameter::values).findFirst().orElse(fallback);
    }
    private static float scalar(Jx3ParticleMaterials.Material material, String name, float fallback) {
        return parameter(material, name, List.of(fallback)).get(0);
    }
    private static String texture(Jx3ParticleMaterials.Material material, String name) {
        String path = material.parameters.stream().filter(p -> p.name().equals(name) && p.texture() != null)
                .map(Jx3ParticleMaterials.Parameter::texture).findFirst().orElse("").toLowerCase(Locale.ROOT);
        return switch (path) {
            case "data/source/other/特效/贴图/qt_其他/j_角色箭头01_60.tga" -> "world/direction_60";
            case "data/source/other/特效/贴图/qt_其他/j_角色箭头02_30.tga" -> "world/direction_30";
            case "data/source/other/特效/贴图/qt_其他/j_角色箭头02_90.tga" -> "world/direction_90";
            case "data/source/other/特效/贴图/qt_其他/j_角色箭头02_135.tga" -> "world/direction_135";
            case "data/source/other/特效/贴图/qt_其他/j_角色箭头02_180.tga" -> "world/direction_180";
            case "data/source/other/特效/贴图/qt_其他/j_角色箭头空02_30.tga" -> "world/direction_hollow_30";
            case "data/source/other/特效/贴图/qt_其他/j_角色箭头空01_60.tga" -> "world/direction_hollow_60";
            case "data/source/other/特效/贴图/qt_其他/j_角色箭头空02_90.tga" -> "world/direction_hollow_90";
            case "data/source/other/特效/贴图/qt_其他/j_角色箭头空02_135.tga" -> "world/direction_hollow_135";
            case "data/source/other/特效/贴图/qt_其他/j_角色箭头空02_180.tga" -> "world/direction_hollow_180";
            case "data/source/other/特效/贴图/gx_光效/a_alpha10.tga" -> "world/facing_alpha";
            case "data/source/other/特效/贴图/gx_光效/gq_光球04_1.tga" -> "world/facing_orb";
            case "data/source/other/特效/贴图/yw_烟雾/yw_j烟雾8.tga" -> "world/facing_smoke";
            case "data/source/other/特效/贴图/qt_其他/j_角色箭头花纹_60.tga" -> "world/facing_pattern_60";
            case "data/source/other/特效/贴图/qt_其他/j_角色箭头花纹_30.tga" -> "world/facing_pattern_30";
            case "data/source/other/特效/贴图/qt_其他/j_角色箭头花纹_90.tga" -> "world/facing_pattern_90";
            case "data/source/other/特效/贴图/qt_其他/j_角色箭头花纹_135.tga" -> "world/facing_pattern_135";
            case "data/source/other/特效/贴图/qt_其他/j_角色箭头花纹_180.tga" -> "world/facing_pattern_180";
            default -> "";
        };
    }
    private static RenderType type(UiSkinDefinition.Sprite color, UiSkinDefinition.Sprite mask) {
        return TYPES.computeIfAbsent(color.texture + '|' + mask.texture, ignored -> create(
                "jx3_facing_layer", DefaultVertexFormat.POSITION_COLOR_TEX, VertexFormat.Mode.QUADS, 4096, false, true,
                CompositeState.builder().setShaderState(new ShaderStateShard(() -> shader))
                        .setTextureState(MultiTextureStateShard.builder().add(new ResourceLocation(color.texture), true, false)
                                .add(new ResourceLocation(mask.texture), true, false).build())
                        // The source material's depth switch is part of an
                        // unavailable FX formula, not evidence for disabling
                        // the mesh's hardware depth test. Keep ground below
                        // intervening entities rather than painting over them.
                        .setTransparencyState(ALPHA).setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL).createCompositeState(false)));
    }
    private static void bounds(String name, UiSkinDefinition.Sprite sprite) {
        shader.getUniform(name).set(sprite.u / (float) sprite.textureWidth, sprite.v / (float) sprite.textureHeight,
                sprite.width / (float) sprite.textureWidth, sprite.height / (float) sprite.textureHeight);
    }
    private static void vector(String uniform, Jx3ParticleMaterials.Material material, String name, float x, float y) {
        var value = parameter(material, name, List.of(x, y));
        if (value.size() != 2) throw new IllegalArgumentException("Original facing UV vector has wrong dimension: " + name);
        shader.getUniform(uniform).set(value.get(0), value.get(1));
    }
    public static void render(RenderLevelStageEvent event) {
        renderedTarget = null;
        lastDrawnLayers = 0;
        var mc = Minecraft.getInstance();
        var target = Jx3TargetMarkers.selectedTarget(mc);
        if (!ready() || target == null) { animatedTarget = null; return; }
        boolean enemy = !mc.player.isAlliedTo(target) && (target instanceof net.minecraft.world.entity.monster.Enemy
                || target instanceof net.minecraft.world.entity.player.Player);
        if (!(enemy ? HudSettings.get().targetFacingEnemy : HudSettings.get().targetFacingOther)) { animatedTarget = null; return; }
        double tick = mc.level.getGameTime() + event.getPartialTick();
        if (!target.getUUID().equals(animatedTarget)) { animatedTarget = target.getUUID(); selectedAt = tick; }
        double seconds = (tick - selectedAt) / 20;
        var mesh = Jx3UiSkin.mesh("selection/arrow");
        int angle = HudSettings.get().targetFacingAngle;
        boolean hollow = HudSettings.get().targetFacingHollow;
        var profiles = Jx3UiSkin.facingLayers(angle, hollow);
        var materials = materials(angle, hollow);
        // Fit one common source-unit scale to the base. Each other layer keeps
        // its own native percentage dimensions and translation relative to it.
        // The user's real JX3 reference has a fan several body lengths wide.
        // Calibrate the MC attachment to that view; retain all native relative
        // layer percentages instead of shrinking the cue into a foot marker.
        float length = (float) (Math.max(4f, Math.max(target.getBbHeight() * 4f, target.getBbWidth() * 3f)) * HudSettings.get().targetFacingScale);
        // Calibrate once against the original 60-degree baseline. Wider solid
        // variants have their own 273/295-percent sizes; do not normalize them away.
        float units = Jx3UiSkin.facingLayers(60).get(0).unitsForLength(mesh, length);
        float yaw = Mth.rotLerp(event.getPartialTick(), target.yBodyRotO, target.yBodyRot);
        double x = Mth.lerp(event.getPartialTick(), target.xOld, target.getX());
        double y = Mth.lerp(event.getPartialTick(), target.yOld, target.getY());
        double z = Mth.lerp(event.getPartialTick(), target.zOld, target.getZ());
        int drawn = 0;
        for (int layer = 0; layer < profiles.size(); layer++) {
            var material = materials.get(layer);
            String colorName = texture(material, "颜色贴图"), maskName = texture(material, "通道贴图");
            if (!Jx3UiSkin.has(colorName) || (!maskName.isEmpty() && !Jx3UiSkin.has(maskName))) continue;
            var color = Jx3UiSkin.sprite(colorName);
            var mask = maskName.isEmpty() ? color : Jx3UiSkin.sprite(maskName);
            var profile = profiles.get(layer);
            double motionTime = profile.resetUv() ? seconds % profile.lifetimeSeconds() : seconds;
            shader.getUniform("MotionTime").set((float) motionTime);
            shader.getUniform("MaskEnabled").set(maskName.isEmpty() ? 0f : 1f);
            shader.getUniform("Brightness").set(scalar(material, "亮度", 1));
            shader.getUniform("Opacity").set(HudSettings.get().targetFacingAlpha / 255f);
            bounds("ColorBounds", color); bounds("MaskBounds", mask);
            boolean single = maskName.isEmpty();
            vector("ColorOffset", material, single ? "UV偏移" : "颜色UV偏移", 0, 0);
            vector("ColorScale", material, single ? "UV缩放" : "颜色UV缩放", 1, 1);
            vector("ColorSpeed", material, single ? "UV速度" : "颜色UV速度", 0, 0);
            vector("MaskOffset", material, "通道UV偏移", 0, 0);
            vector("MaskScale", material, "通道UV缩放", 1, 1);
            vector("MaskSpeed", material, "通道UV速度 ", 0, 0);
            shader.getUniform("ColorRotation").set(scalar(material, single ? "UV旋转" : "颜色UV旋转", 0));
            shader.getUniform("MaskRotation").set(scalar(material, "通道UV旋转", 0));
            shader.getUniform("ColorRepeat").set(scalar(material, "颜色贴图单次<-->颜色贴图重复", 1));
            shader.getUniform("MaskRepeat").set(scalar(material, "通道贴图单次<-->通道贴图重复", 1));
            var baseColor = parameter(material, "BaseColor", List.of(1f, 1f, 1f, 1f));
            shader.getUniform("BaseColor").set(baseColor.get(0), baseColor.get(1), baseColor.get(2), baseColor.get(3));
            if (layer == 1) lastScrollingV = (float) motionTime * parameter(material, "通道UV速度 ", List.of(0f, 0f)).get(1);
            if (draw(mesh, profile, color, mask, units, yaw, x, y, z, target, event, layer)) { drawn++; renderedLayers++; }
        }
        if (drawn > 0) { renderedTarget = target.getUUID(); renderedAngle = angle; renderedHollow = hollow; renderedFrames++; }
        lastDrawnLayers = drawn;
    }
    private static boolean draw(Jx3StaticMesh mesh, Jx3FacingProfile profile, UiSkinDefinition.Sprite sprite,
                                UiSkinDefinition.Sprite mask, float units, float yaw, double x, double y, double z,
                                LivingEntity target, RenderLevelStageEvent event, int layer) {
        var mc = Minecraft.getInstance();
        var points = new Vec3[mesh.vertexCount()];
        for (int i = 0; i < points.length; i++) {
            var offset = profile.point(mesh.vertex(i), yaw, units);
            double px = x + offset.x(), pz = z + offset.z();
            if (!mc.level.hasChunkAt(BlockPos.containing(px, y, pz))) continue;
            var hit = mc.level.clip(new ClipContext(new Vec3(px, y + .6, pz), new Vec3(px, y - 2.5, pz),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target));
            if (hit.getType() == HitResult.Type.BLOCK && hit.getDirection() == net.minecraft.core.Direction.UP)
                points[i] = hit.getLocation().add(0, .012 + layer * .002, 0);
        }
        var pose = event.getPoseStack();
        var camera = event.getCamera().getPosition();
        pose.pushPose(); pose.translate(-camera.x, -camera.y, -camera.z);
        var buffers = mc.renderBuffers().bufferSource();
        var type = type(sprite, mask);
        var vertices = buffers.getBuffer(type);
        var color = profile.color();
        int triangles = 0;
        for (int triangle = 0; triangle < mesh.triangleCount(); triangle++) {
            int a = mesh.index(triangle * 3), b = mesh.index(triangle * 3 + 1), c = mesh.index(triangle * 3 + 2);
            if (points[a] == null || points[b] == null || points[c] == null) continue;
            double low = Math.min(points[a].y, Math.min(points[b].y, points[c].y));
            double high = Math.max(points[a].y, Math.max(points[b].y, points[c].y));
            if (high - low > 1.5) continue;
            for (int corner : CORNERS) {
                int index = mesh.index(triangle * 3 + corner);
                var point = points[index]; var source = mesh.vertex(index);
                // Normalized original UVs: material transforms are applied by
                // the shader before mapping to the independently retained image.
                vertices.vertex(pose.last().pose(), (float) point.x, (float) point.y, (float) point.z)
                        .color(color.red(), color.green(), color.blue(), color.alpha()).uv(source.u(), source.v()).endVertex();
            }
            triangles++;
        }
        // Flush before changing uniforms or the following original layer's textures.
        buffers.endBatch(type); pose.popPose();
        return triangles > 0;
    }
}
