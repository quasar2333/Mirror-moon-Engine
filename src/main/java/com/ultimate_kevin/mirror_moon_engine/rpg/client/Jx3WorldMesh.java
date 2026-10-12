package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3StaticMesh;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.UiSkinDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Unlit base texture/geometry adapter. Native PSS materials/animation remain pending. */
public final class Jx3WorldMesh {
    private static final int[] CORNERS = {0, 2, 1, 1};
    private Jx3WorldMesh() {}

    public static void draw(Jx3StaticMesh mesh, UiSkinDefinition.Sprite sprite, PoseStack pose,
                            MultiBufferSource.BufferSource buffers) {
        var type = RenderType.text(new ResourceLocation(sprite.texture));
        var vertices = buffers.getBuffer(type);
        for (int triangle = 0; triangle < mesh.triangleCount(); triangle++) {
            // Original D3D faces use the opposite front winding from OpenGL.
            // A repeated last vertex represents the original triangle in the
            // quad render type; its second triangle is degenerate, not new art.
            for (int corner : CORNERS) {
                var point = mesh.vertex(mesh.index(triangle * 3 + corner));
                float u = (sprite.u + point.u() * sprite.width) / sprite.textureWidth;
                float v = (sprite.v + point.v() * sprite.height) / sprite.textureHeight;
                vertices.vertex(pose.last().pose(), point.x(), point.y(), point.z())
                        .color(255, 255, 255, 255).uv(u, v).uv2(15728880).endVertex();
            }
        }
        buffers.endBatch(type);
    }
}
