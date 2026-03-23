package com.ultimate_kevin.mirror_moon_engine.skill.projectile;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

/**
 * 投射物渲染器 — 用简单的发光方块表示投射物
 * 调试模式下额外显示碰撞箱和轨迹
 */
@Environment(EnvType.CLIENT)
public class SkillProjectileRenderer extends EntityRenderer<SkillProjectileEntity> {

    private static final Identifier TEXTURE = new Identifier("mirror_moon_engine", "textures/entity/skill_projectile.png");

    public SkillProjectileRenderer(EntityRendererFactory.Context context) {
        super(context);
    }

    @Override
    public void render(SkillProjectileEntity entity, float yaw, float tickDelta,
                       MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
        matrices.push();

        // 简单的发光立方体渲染
        float size = entity.getHitboxRadius();
        Matrix4f mat = matrices.peek().getPositionMatrix();

        VertexConsumer buffer = vertexConsumers.getBuffer(RenderLayer.getDebugLineStrip(2.0));

        int color = entity.getProjectileColor();
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        float a = ((color >> 24) & 0xFF) / 255f;

        // 绘制小方块线框
        drawWireBox(buffer, mat, -size, -size, -size, size, size, size, r, g, b, a);

        matrices.pop();
        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }

    private void drawWireBox(VertexConsumer buf, Matrix4f mat,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float r, float g, float b, float a) {
        // 底面
        buf.vertex(mat, x1, y1, z1).color(r, g, b, a).normal(0, 0, 1).next();
        buf.vertex(mat, x2, y1, z1).color(r, g, b, a).normal(0, 0, 1).next();
        buf.vertex(mat, x2, y1, z2).color(r, g, b, a).normal(0, 0, 1).next();
        buf.vertex(mat, x1, y1, z2).color(r, g, b, a).normal(0, 0, 1).next();
        buf.vertex(mat, x1, y1, z1).color(r, g, b, a).normal(0, 0, 1).next();

        // 连到顶面
        buf.vertex(mat, x1, y2, z1).color(r, g, b, a).normal(0, 0, 1).next();
        buf.vertex(mat, x2, y2, z1).color(r, g, b, a).normal(0, 0, 1).next();
        buf.vertex(mat, x2, y1, z1).color(r, g, b, a).normal(0, 0, 1).next();
        buf.vertex(mat, x2, y2, z1).color(r, g, b, a).normal(0, 0, 1).next();
        buf.vertex(mat, x2, y2, z2).color(r, g, b, a).normal(0, 0, 1).next();
        buf.vertex(mat, x2, y1, z2).color(r, g, b, a).normal(0, 0, 1).next();
        buf.vertex(mat, x2, y2, z2).color(r, g, b, a).normal(0, 0, 1).next();
        buf.vertex(mat, x1, y2, z2).color(r, g, b, a).normal(0, 0, 1).next();
        buf.vertex(mat, x1, y1, z2).color(r, g, b, a).normal(0, 0, 1).next();
        buf.vertex(mat, x1, y2, z2).color(r, g, b, a).normal(0, 0, 1).next();
        buf.vertex(mat, x1, y2, z1).color(r, g, b, a).normal(0, 0, 1).next();
    }

    @Override
    public Identifier getTexture(SkillProjectileEntity entity) {
        return TEXTURE;
    }
}
