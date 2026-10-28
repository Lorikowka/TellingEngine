package com.storyengine.interaction.client.hint.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Matrix4f;
import com.mojang.math.Quaternion;
import com.storyengine.StoryEngineMod;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;

public final class FocusRingDrawer {
    private static final ResourceLocation R = new ResourceLocation(StoryEngineMod.MOD_ID, "textures/gui/hint/ring.png");
    private static final ResourceLocation D = new ResourceLocation(StoryEngineMod.MOD_ID, "textures/gui/hint/dot.png");

    private FocusRingDrawer() {}

    public static void draw(PoseStack ps, float sizeRing, float sizeDot, float alphaRing, float alphaDot,
                            boolean active, int ringArgb, int dotArgb) {
        if (alphaRing <= 0.001f && alphaDot <= 0.001f) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        // Маркеры должны быть видны на интерактивных блоках даже когда их
        // billboard-центр находится внутри модели блока.
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        if (alphaRing > 0.001f) {
            quad(ps, R, sizeRing, alphaRing, ringArgb);
        }
        if (active && alphaDot > 0.001f) {
            quad(ps, D, sizeDot, alphaDot, dotArgb);
        }
        RenderSystem.depthMask(true);
    }

    private static void quad(PoseStack ps, ResourceLocation tex, float sz, float a, int argb) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, tex);
        float r = ((argb >>> 16) & 0xFF) / 255.0f;
        float g = ((argb >>> 8) & 0xFF) / 255.0f;
        float b = (argb & 0xFF) / 255.0f;
        float alpha = a * ((argb >>> 24) & 0xFF) / 255.0f;
        RenderSystem.setShaderColor(r, g, b, alpha);
        float h = sz * 0.5f;
        Matrix4f m = ps.last().pose();
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        builder.vertex(m, -h, -h, 0f).uv(0f, 1f).color(r, g, b, alpha).endVertex();
        builder.vertex(m, h, -h, 0f).uv(1f, 1f).color(r, g, b, alpha).endVertex();
        builder.vertex(m, h, h, 0f).uv(1f, 0f).color(r, g, b, alpha).endVertex();
        builder.vertex(m, -h, h, 0f).uv(0f, 0f).color(r, g, b, alpha).endVertex();
        BufferUploader.drawWithShader(builder.end());
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }
}
