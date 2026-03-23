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
 * 技能 3D 调试渲染器
 * - hover 技能按钮时：绘制射程球体（XZ + XY + YZ 三圈）
 * - 锁定目标时：绘制攻击连线 + 目标框
 * - 施法成功时：攻击闪光
 */
@Environment(EnvType.CLIENT)
public final class SkillDebugRenderer {

    private static boolean enabled = false;
    private static final List<AttackFlash> attackFlashes = new CopyOnWriteArrayList<>();
    private static final int FLASH_DURATION_MS = 1000;

    private SkillDebugRenderer() {}

    public static void toggle() { enabled = !enabled; }
    public static boolean isEnabled() { return enabled; }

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

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        RenderSystem.enableDepthTest(); // 开启深度测试，让范围球体更有 3D 感

        Vec3d playerPos = client.player.getPos();
        Vec3d playerCenter = playerPos.add(0, client.player.getHeight() / 2, 0);
        TargetingContext targeting = TargetingContext.getInstance();

        // 1. hover 技能按钮时绘制对应射程球体
        String hoveredSkill = SkillDebugHud.getHoveredSkillId();
        if (!hoveredSkill.isEmpty()) {
            SkillTemplate template = SkillTemplateRegistry.get(hoveredSkill);
            if (template != null && template.range() > 0) {
                // 画一个更立体的球
                drawRangeSphere(matrices, playerCenter, template.range(), getSkillColor(template));
            }
        }

        // 后续的连线、目标框、闪光需要透视遮挡，所以关闭深度测试
        RenderSystem.disableDepthTest();

        // 2. 锁定目标连线
        drawTargetLine(matrices, client, playerCenter, targeting);

        // 3. 软索敌框
        drawSoftTargetBox(matrices, client, targeting);

        // 4. 攻击闪光
        drawAttackFlashes(matrices);

        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        matrices.pop();
    }

    /** 绘制射程球体（水平圈 + 两个垂直圈） */
    private static void drawRangeSphere(MatrixStack matrices, Vec3d center, double radius, int color) {
        int segments = 64;
        // XZ 平面 — 水平圈
        drawCircleXZ(matrices, center, radius, segments, color);
        // XY 平面 — 垂直圈（正面）
        drawCircleXY(matrices, center, radius, segments, color);
        // YZ 平面 — 垂直圈（侧面）
        drawCircleYZ(matrices, center, radius, segments, color);

        // 额外45度、-45度绕 X 轴倾斜圈（增强球体立体感）
        drawCircleTilted(matrices, center, radius, segments, color, Math.PI / 4);
        drawCircleTilted(matrices, center, radius, segments, color, -Math.PI / 4);

        // 额外45度、-45度绕 Y 轴倾斜圈（增强球体立体感）
        drawCircleTiltedY(matrices, center, radius, segments, color, Math.PI / 4);
        drawCircleTiltedY(matrices, center, radius, segments, color, -Math.PI / 4);
    }

    /** 根据技能类型选择不同颜色 */
    private static int getSkillColor(SkillTemplate template) {
        var mode = template.targetMode();
        if (mode == com.ultimate_kevin.mirror_moon_engine.skill.model.SkillTargetMode.TARGETED) return 0x80FF4444;
        if (mode == com.ultimate_kevin.mirror_moon_engine.skill.model.SkillTargetMode.SELF) return 0x8044FF44;
        if (mode == com.ultimate_kevin.mirror_moon_engine.skill.model.SkillTargetMode.GROUND) return 0x80FFAA00;
        return 0x8000CCFF;
    }

    // ——— 目标相关 ———

    private static void drawTargetLine(MatrixStack matrices, MinecraftClient client,
                                       Vec3d playerCenter, TargetingContext targeting) {
        int hardLockId = targeting.getHardLockEntityId();
        if (hardLockId < 0 || client.world == null) return;

        Entity lockEntity = client.world.getEntityById(hardLockId);
        if (lockEntity == null || !lockEntity.isAlive()) return;

        Vec3d targetCenter = lockEntity.getPos().add(0, lockEntity.getHeight() / 2, 0);
        drawLine(matrices, playerCenter, targetCenter, 0xFFFF3333);
        drawCross(matrices, targetCenter, 0.5, 0xFFFFFF00);

        if (lockEntity instanceof LivingEntity living) {
            drawEntityBox(matrices, living, 0xCCFF4444);
        }

        // 距离标记线（显示从玩家到最大射程处的刻度）
        String hoveredSkill = SkillDebugHud.getHoveredSkillId();
        if (!hoveredSkill.isEmpty()) {
            SkillTemplate template = SkillTemplateRegistry.get(hoveredSkill);
            if (template != null) {
                double dist = client.player.distanceTo(lockEntity);
                int lineColor = dist <= template.range() ? 0xFF44FF44 : 0xFFFF4444;
                drawLine(matrices, playerCenter, targetCenter, lineColor);
            }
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

    // ——— 圆圈绘制 ———

    /** XZ 平面水平圈 */
    private static void drawCircleXZ(MatrixStack matrices, Vec3d center, double radius, int segments, int color) {
        float[] rgba = unpackColor(color);
        Matrix4f mat = matrices.peek().getPositionMatrix();
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();

        RenderSystem.lineWidth(2.0f);
        buf.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < segments; i++) {
            double a1 = 2 * Math.PI * i / segments;
            double a2 = 2 * Math.PI * (i + 1) / segments;
            buf.vertex(mat, f(center.x + Math.cos(a1) * radius), f(center.y), f(center.z + Math.sin(a1) * radius))
                    .color(rgba[0], rgba[1], rgba[2], rgba[3]).next();
            buf.vertex(mat, f(center.x + Math.cos(a2) * radius), f(center.y), f(center.z + Math.sin(a2) * radius))
                    .color(rgba[0], rgba[1], rgba[2], rgba[3]).next();
        }
        tess.draw();
    }

    /** XY 平面垂直圈（正面） */
    private static void drawCircleXY(MatrixStack matrices, Vec3d center, double radius, int segments, int color) {
        float[] rgba = unpackColor(color);
        Matrix4f mat = matrices.peek().getPositionMatrix();
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();

        RenderSystem.lineWidth(2.0f);
        buf.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < segments; i++) {
            double a1 = 2 * Math.PI * i / segments;
            double a2 = 2 * Math.PI * (i + 1) / segments;
            buf.vertex(mat, f(center.x + Math.cos(a1) * radius), f(center.y + Math.sin(a1) * radius), f(center.z))
                    .color(rgba[0], rgba[1], rgba[2], rgba[3]).next();
            buf.vertex(mat, f(center.x + Math.cos(a2) * radius), f(center.y + Math.sin(a2) * radius), f(center.z))
                    .color(rgba[0], rgba[1], rgba[2], rgba[3]).next();
        }
        tess.draw();
    }

    /** YZ 平面垂直圈（侧面） */
    private static void drawCircleYZ(MatrixStack matrices, Vec3d center, double radius, int segments, int color) {
        float[] rgba = unpackColor(color);
        Matrix4f mat = matrices.peek().getPositionMatrix();
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();

        RenderSystem.lineWidth(2.0f);
        buf.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < segments; i++) {
            double a1 = 2 * Math.PI * i / segments;
            double a2 = 2 * Math.PI * (i + 1) / segments;
            buf.vertex(mat, f(center.x), f(center.y + Math.cos(a1) * radius), f(center.z + Math.sin(a1) * radius))
                    .color(rgba[0], rgba[1], rgba[2], rgba[3]).next();
            buf.vertex(mat, f(center.x), f(center.y + Math.cos(a2) * radius), f(center.z + Math.sin(a2) * radius))
                    .color(rgba[0], rgba[1], rgba[2], rgba[3]).next();
        }
        tess.draw();
    }

    /** 倾斜圈 */
    private static void drawCircleTilted(MatrixStack matrices, Vec3d center, double radius,
                                         int segments, int color, double tiltAngle) {
        float[] rgba = unpackColor(color);
        float cosT = (float) Math.cos(tiltAngle);
        float sinT = (float) Math.sin(tiltAngle);
        Matrix4f mat = matrices.peek().getPositionMatrix();
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();

        RenderSystem.lineWidth(1.5f);
        buf.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < segments; i++) {
            double a1 = 2 * Math.PI * i / segments;
            double a2 = 2 * Math.PI * (i + 1) / segments;

            float x1 = (float) (Math.cos(a1) * radius);
            float y1 = (float) (Math.sin(a1) * radius);
            float x2 = (float) (Math.cos(a2) * radius);
            float y2 = (float) (Math.sin(a2) * radius);

            // 绕 X 轴旋转 tiltAngle
            buf.vertex(mat, f(center.x + x1), f(center.y + y1 * cosT), f(center.z + y1 * sinT))
                    .color(rgba[0], rgba[1], rgba[2], rgba[3] * 0.5f).next();
            buf.vertex(mat, f(center.x + x2), f(center.y + y2 * cosT), f(center.z + y2 * sinT))
                    .color(rgba[0], rgba[1], rgba[2], rgba[3] * 0.5f).next();
        }
        tess.draw();
    }

    /** 绕 Y 轴倾斜的圆圈 */
    private static void drawCircleTiltedY(MatrixStack matrices, Vec3d center, double radius,
                                         int segments, int color, double tiltAngle) {
        float[] rgba = unpackColor(color);
        float cosT = (float) Math.cos(tiltAngle);
        float sinT = (float) Math.sin(tiltAngle);
        Matrix4f mat = matrices.peek().getPositionMatrix();
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();

        RenderSystem.lineWidth(1.5f);
        buf.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < segments; i++) {
            double a1 = 2 * Math.PI * i / segments;
            double a2 = 2 * Math.PI * (i + 1) / segments;

            float x1 = (float) (Math.cos(a1) * radius);
            float z1 = (float) (Math.sin(a1) * radius);
            float x2 = (float) (Math.cos(a2) * radius);
            float z2 = (float) (Math.sin(a2) * radius);

            // 绕 Y 轴旋转 tiltAngle，这里以XZ为平面
            buf.vertex(mat, f(center.x + x1 * cosT + z1 * sinT), f(center.y), f(center.z - x1 * sinT + z1 * cosT))
                    .color(rgba[0], rgba[1], rgba[2], rgba[3] * 0.5f).next();
            buf.vertex(mat, f(center.x + x2 * cosT + z2 * sinT), f(center.y), f(center.z - x2 * sinT + z2 * cosT))
                    .color(rgba[0], rgba[1], rgba[2], rgba[3] * 0.5f).next();
        }
        tess.draw();
    }

    // ——— 基础绘制 ———

    private static void drawLine(MatrixStack matrices, Vec3d from, Vec3d to, int color) {
        float[] rgba = unpackColor(color);
        Matrix4f mat = matrices.peek().getPositionMatrix();
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder buf = tess.getBuffer();

        RenderSystem.lineWidth(3.0f);
        buf.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        buf.vertex(mat, f(from.x), f(from.y), f(from.z)).color(rgba[0], rgba[1], rgba[2], rgba[3]).next();
        buf.vertex(mat, f(to.x), f(to.y), f(to.z)).color(rgba[0], rgba[1], rgba[2], rgba[3]).next();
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

    // ——— 工具 ———

    private static float f(double d) { return (float) d; }

    private static float[] unpackColor(int color) {
        return new float[]{
                ((color >> 16) & 0xFF) / 255f,
                ((color >> 8) & 0xFF) / 255f,
                (color & 0xFF) / 255f,
                ((color >> 24) & 0xFF) / 255f
        };
    }

    private record AttackFlash(Vec3d from, Vec3d to, int color, long timestamp) {}
}
