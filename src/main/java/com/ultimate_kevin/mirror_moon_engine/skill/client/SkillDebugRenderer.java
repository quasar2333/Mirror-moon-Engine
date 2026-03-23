package com.ultimate_kevin.mirror_moon_engine.skill.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillTemplate;
import com.ultimate_kevin.mirror_moon_engine.skill.runtime.SkillTemplateRegistry;
import com.ultimate_kevin.mirror_moon_engine.skill.targeting.TargetingContext;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 技能可视化调试渲染器 — 在3D世界中绘制调试线条
 * 射程圈、攻击连线、目标高亮框、攻击闪光
 */
@Environment(EnvType.CLIENT)
public final class SkillDebugRenderer {

    private static boolean enabled = false;
    private static final List<AttackFlash> attackFlashes = new CopyOnWriteArrayList<>();
    private static final int FLASH_DURATION_MS = 1000;

    private SkillDebugRenderer() {}

    public static void toggle() { enabled = !enabled; }
    public static boolean isEnabled() { return enabled; }

    /** 记录一次攻击闪光 */
    public static void flashAttack(Vec3d from, Vec3d to, int color) {
        attackFlashes.add(new AttackFlash(from, to, color, System.currentTimeMillis()));
    }

    /** WorldRenderEvents.LAST 回调 */
    public static void render(WorldRenderContext context) {
        if (!enabled) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;

        Vec3d camPos = context.camera().getPos();
        MatrixStack matrices = context.matrixStack();
        matrices.push();
        matrices.translate(-camPos.x, -camPos.y, -camPos.z);

        // 设置渲染状态：关闭深度测试以确保调试线始终可见
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);

        Vec3d playerPos = client.player.getPos().add(0, 0.05, 0);
        Vec3d playerCenter = client.player.getPos().add(0, client.player.getHeight() / 2, 0);
        ClientSkillData skillData = ClientSkillData.getInstance();
        TargetingContext targeting = TargetingContext.getInstance();

        // 1. 射程圈
        drawSkillRangeCircles(matrices, playerPos, skillData);

        // 2. 硬锁定目标连线 + 框
        drawTargetLine(matrices, client, playerCenter, targeting);

        // 3. 软索敌候选框
        drawSoftTargetBox(matrices, client, targeting);

        // 4. 攻击闪光
        drawAttackFlashes(matrices);

        // 恢复渲染状态
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        matrices.pop();
    }

    // ——— 绘制逻辑 ———

    private static void drawSkillRangeCircles(MatrixStack matrices, Vec3d center, ClientSkillData data) {
        double maxRange = 0;
        for (int slot = 0; slot < 12; slot++) {
            String skillId = data.getSkillInSlot(slot);
            if (skillId.isEmpty()) continue;
            SkillTemplate template = SkillTemplateRegistry.get(skillId);
            if (template != null && template.range() > maxRange) {
                maxRange = template.range();
            }
        }
        if (maxRange <= 0) return;
        drawCircle(matrices, center, maxRange, 64, 0x6000FFFF);
    }

    private static void drawTargetLine(MatrixStack matrices, MinecraftClient client,
                                       Vec3d playerCenter, TargetingContext targeting) {
        int hardLockId = targeting.getHardLockEntityId();
        if (hardLockId < 0 || client.world == null) return;

        Entity lockEntity = client.world.getEntityById(hardLockId);
        if (lockEntity == null || !lockEntity.isAlive()) return;

        Vec3d targetCenter = lockEntity.getPos().add(0, lockEntity.getHeight() / 2, 0);

        // 红色攻击连线
        drawLine(matrices, playerCenter, targetCenter, 0xFFFF3333);

        // 目标十字
        drawCross(matrices, targetCenter, 0.5, 0xFFFFFF00);

        // 目标包围盒
        if (lockEntity instanceof LivingEntity living) {
            drawEntityBox(matrices, living, 0xCCFF4444);
        }
    }

    private static void drawSoftTargetBox(MatrixStack matrices, MinecraftClient client,
                                          TargetingContext targeting) {
        int softId = targeting.getSoftCandidateEntityId();
        if (softId < 0 || softId == targeting.getHardLockEntityId()) return;
        if (client.world == null) return;

        Entity entity = client.world.getEntityById(softId);
        if (entity instanceof LivingEntity living && living.isAlive()) {
            drawEntityBox(matrices, living, 0x88FFFFFF);
        }
    }

    private static void drawAttackFlashes(MatrixStack matrices) {
        long now = System.currentTimeMillis();
        attackFlashes.removeIf(f -> now - f.timestamp > FLASH_DURATION_MS);
        for (AttackFlash flash : attackFlashes) {
            float age = (now - flash.timestamp) / (float) FLASH_DURATION_MS;
            int alpha = (int) ((1f - age) * 255);
            int fadedColor = (Math.max(20, alpha) << 24) | (flash.color & 0x00FFFFFF);
            drawLine(matrices, flash.from, flash.to, fadedColor);
            drawCross(matrices, flash.to, 0.3 + age * 0.5, fadedColor);
        }
    }

    // ——— 底层绘制 ———

    private static void drawLine(MatrixStack matrices, Vec3d from, Vec3d to, int color) {
        float a = ((color >> 24) & 0xFF) / 255f;
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;

        Matrix4f mat = matrices.peek().getPositionMatrix();
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();

        RenderSystem.lineWidth(3.0f);
        buf.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        buf.vertex(mat, (float) from.x, (float) from.y, (float) from.z).color(r, g, b, a).next();
        buf.vertex(mat, (float) to.x, (float) to.y, (float) to.z).color(r, g, b, a).next();
        tess.draw();
    }

    private static void drawCircle(MatrixStack matrices, Vec3d center, double radius, int segments, int color) {
        float a = ((color >> 24) & 0xFF) / 255f;
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        float cx = (float) center.x;
        float cy = (float) center.y;
        float cz = (float) center.z;

        Matrix4f mat = matrices.peek().getPositionMatrix();
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();

        RenderSystem.lineWidth(2.0f);
        buf.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < segments; i++) {
            double a1 = 2 * Math.PI * i / segments;
            double a2 = 2 * Math.PI * (i + 1) / segments;
            float x1 = (float) (cx + Math.cos(a1) * radius);
            float z1 = (float) (cz + Math.sin(a1) * radius);
            float x2 = (float) (cx + Math.cos(a2) * radius);
            float z2 = (float) (cz + Math.sin(a2) * radius);
            buf.vertex(mat, x1, cy, z1).color(r, g, b, a).next();
            buf.vertex(mat, x2, cy, z2).color(r, g, b, a).next();
        }
        tess.draw();
    }

    private static void drawCross(MatrixStack matrices, Vec3d c, double size, int color) {
        drawLine(matrices, c.add(-size, 0, 0), c.add(size, 0, 0), color);
        drawLine(matrices, c.add(0, -size, 0), c.add(0, size, 0), color);
        drawLine(matrices, c.add(0, 0, -size), c.add(0, 0, size), color);
    }

    private static void drawEntityBox(MatrixStack matrices, LivingEntity entity, int color) {
        Vec3d pos = entity.getPos();
        float w = entity.getWidth() / 2f;
        float h = entity.getHeight();

        Vec3d[] bot = {
                new Vec3d(pos.x - w, pos.y, pos.z - w),
                new Vec3d(pos.x + w, pos.y, pos.z - w),
                new Vec3d(pos.x + w, pos.y, pos.z + w),
                new Vec3d(pos.x - w, pos.y, pos.z + w)
        };
        Vec3d[] top = {
                new Vec3d(pos.x - w, pos.y + h, pos.z - w),
                new Vec3d(pos.x + w, pos.y + h, pos.z - w),
                new Vec3d(pos.x + w, pos.y + h, pos.z + w),
                new Vec3d(pos.x - w, pos.y + h, pos.z + w)
        };

        for (int i = 0; i < 4; i++) {
            drawLine(matrices, bot[i], bot[(i + 1) % 4], color);
            drawLine(matrices, top[i], top[(i + 1) % 4], color);
            drawLine(matrices, bot[i], top[i], color);
        }
    }

    private record AttackFlash(Vec3d from, Vec3d to, int color, long timestamp) {}
}
