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
 * 用线条描绘技能射程、攻击连线、目标状态等
 */
@Environment(EnvType.CLIENT)
public final class SkillDebugRenderer {

    private static boolean enabled = false;

    // 临时攻击闪光事件缓存
    private static final List<AttackFlash> attackFlashes = new CopyOnWriteArrayList<>();
    private static final int FLASH_DURATION_TICKS = 20; // 1秒

    private SkillDebugRenderer() {}

    /** 切换调试可视化开关 */
    public static void toggle() {
        enabled = !enabled;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    /** 记录一次攻击事件（从服务端同步触发） */
    public static void flashAttack(Vec3d from, Vec3d to, int color) {
        attackFlashes.add(new AttackFlash(from, to, color, System.currentTimeMillis()));
    }

    /** WorldRenderEvents.LAST 回调 */
    public static void render(WorldRenderContext context) {
        if (!enabled) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;

        Camera camera = context.camera();
        Vec3d camPos = camera.getPos();

        MatrixStack matrices = new MatrixStack();
        matrices.push();
        matrices.translate(-camPos.x, -camPos.y, -camPos.z);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);

        // 获取当前装备技能的射程
        ClientSkillData skillData = ClientSkillData.getInstance();
        TargetingContext targeting = TargetingContext.getInstance();

        Vec3d playerPos = client.player.getPos().add(0, 0.1, 0);

        // 1. 绘制当前装备技能的射程圆
        drawSkillRangeCircles(matrices, playerPos, skillData);

        // 2. 绘制到硬锁定目标的攻击线
        drawTargetLine(matrices, client, playerPos, targeting);

        // 3. 绘制软索敌候选目标框
        drawSoftTargetBox(matrices, client, targeting);

        // 4. 绘制攻击闪光
        drawAttackFlashes(matrices);

        RenderSystem.enableCull();
        RenderSystem.disableBlend();

        matrices.pop();
    }

    /** 绘制技能射程圈 */
    private static void drawSkillRangeCircles(MatrixStack matrices, Vec3d center, ClientSkillData data) {
        // 遍历所有装备的技能，找到最大射程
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

        // 绘制射程圆 (半透明青色)
        drawCircle(matrices, center.x, center.y, center.z, maxRange, 64, 0x8000FFFF);
    }

    /** 绘制到锁定目标的连线 */
    private static void drawTargetLine(MatrixStack matrices, MinecraftClient client,
                                       Vec3d playerPos, TargetingContext targeting) {
        int hardLockId = targeting.getHardLockEntityId();
        if (hardLockId < 0) return;

        Entity lockEntity = client.world.getEntityById(hardLockId);
        if (lockEntity == null || !lockEntity.isAlive()) return;

        Vec3d targetPos = lockEntity.getPos().add(0, lockEntity.getHeight() / 2, 0);
        Vec3d fromPos = playerPos.add(0, client.player.getHeight() / 2, 0);

        // 主线：红色粗线
        drawLine(matrices, fromPos, targetPos, 0xFFFF3333);

        // 目标点：黄色十字
        drawCross(matrices, targetPos, 0.5, 0xFFFFFF00);

        // 距离文本用 HUD 渲染更合适，这里只画线

        // 目标包围盒高亮
        if (lockEntity instanceof LivingEntity living) {
            drawEntityBox(matrices, living, 0xFFFF4444);
        }
    }

    /** 绘制软索敌候选目标的白色框 */
    private static void drawSoftTargetBox(MatrixStack matrices, MinecraftClient client,
                                          TargetingContext targeting) {
        int softId = targeting.getSoftCandidateEntityId();
        if (softId < 0) return;
        // 如果已硬锁定，不重复画
        if (softId == targeting.getHardLockEntityId()) return;

        Entity entity = client.world.getEntityById(softId);
        if (entity instanceof LivingEntity living && living.isAlive()) {
            drawEntityBox(matrices, living, 0xAAFFFFFF);
        }
    }

    /** 绘制攻击闪光线条 */
    private static void drawAttackFlashes(MatrixStack matrices) {
        long now = System.currentTimeMillis();
        attackFlashes.removeIf(flash -> now - flash.timestamp > FLASH_DURATION_TICKS * 50L);

        for (AttackFlash flash : attackFlashes) {
            float age = (now - flash.timestamp) / (FLASH_DURATION_TICKS * 50f);
            int alpha = (int) ((1f - age) * 255);
            alpha = Math.max(0, Math.min(255, alpha));
            int fadedColor = (alpha << 24) | (flash.color & 0x00FFFFFF);

            drawLine(matrices, flash.from, flash.to, fadedColor);
            drawCross(matrices, flash.to, 0.3 + age * 0.5, fadedColor);
        }
    }

    // ——— 底层绘制工具 ———

    /** 绘制3D线段 */
    private static void drawLine(MatrixStack matrices, Vec3d from, Vec3d to, int color) {
        Matrix4f mat = matrices.peek().getPositionMatrix();
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();

        float a = ((color >> 24) & 0xFF) / 255f;
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;

        RenderSystem.lineWidth(3.0f);
        buffer.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        buffer.vertex(mat, (float) from.x, (float) from.y, (float) from.z).color(r, g, b, a).next();
        buffer.vertex(mat, (float) to.x, (float) to.y, (float) to.z).color(r, g, b, a).next();
        tessellator.draw();
    }

    /** 绘制圆圈 */
    private static void drawCircle(MatrixStack matrices, double cx, double cy, double cz,
                                   double radius, int segments, int color) {
        Matrix4f mat = matrices.peek().getPositionMatrix();
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();

        float a = ((color >> 24) & 0xFF) / 255f;
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;

        RenderSystem.lineWidth(2.0f);
        buffer.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < segments; i++) {
            double angle1 = 2 * Math.PI * i / segments;
            double angle2 = 2 * Math.PI * (i + 1) / segments;
            float x1 = (float) (cx + Math.cos(angle1) * radius);
            float z1 = (float) (cz + Math.sin(angle1) * radius);
            float x2 = (float) (cx + Math.cos(angle2) * radius);
            float z2 = (float) (cz + Math.sin(angle2) * radius);
            buffer.vertex(mat, x1, (float) cy, z1).color(r, g, b, a).next();
            buffer.vertex(mat, x2, (float) cy, z2).color(r, g, b, a).next();
        }
        tessellator.draw();
    }

    /** 绘制十字标记 */
    private static void drawCross(MatrixStack matrices, Vec3d center, double size, int color) {
        drawLine(matrices, center.add(-size, 0, 0), center.add(size, 0, 0), color);
        drawLine(matrices, center.add(0, -size, 0), center.add(0, size, 0), color);
        drawLine(matrices, center.add(0, 0, -size), center.add(0, 0, size), color);
    }

    /** 绘制实体包围框 */
    private static void drawEntityBox(MatrixStack matrices, LivingEntity entity, int color) {
        Vec3d pos = entity.getPos();
        float w = entity.getWidth() / 2f;
        float h = entity.getHeight();

        // 八条纵线 + 四条底边 + 四条顶边
        Vec3d[] bottom = {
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

        // 底面
        for (int i = 0; i < 4; i++) {
            drawLine(matrices, bottom[i], bottom[(i + 1) % 4], color);
        }
        // 顶面
        for (int i = 0; i < 4; i++) {
            drawLine(matrices, top[i], top[(i + 1) % 4], color);
        }
        // 纵线
        for (int i = 0; i < 4; i++) {
            drawLine(matrices, bottom[i], top[i], color);
        }
    }

    /** 攻击闪光记录 */
    private record AttackFlash(Vec3d from, Vec3d to, int color, long timestamp) {}
}
