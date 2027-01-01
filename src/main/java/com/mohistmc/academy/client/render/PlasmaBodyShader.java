package com.mohistmc.academy.client.render;

import com.mohistmc.academy.AcademyCraft;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;

/**
 * 1.12.2 PlasmaBodyRenderer 的 shaders/plasma_body.vert+.frag 1.21.1 适配：
 * 保留原光线步进、balls[16] 蓝粉密度场与 alpha² 曲线；通过自定义矩阵 uniform
 * 绑定 RenderSystem 当前 ModelView/Projection 矩阵。
 */
public final class PlasmaBodyShader {

    private static ShaderInstance shader;
    private static RenderType renderType;

    private PlasmaBodyShader() {}

    public static synchronized void ensure() {
        if (shader != null) return;
        try {
            shader = new ShaderInstance(Minecraft.getInstance().getResourceManager(),
                    ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "ac_plasma_body"),
                    DefaultVertexFormat.POSITION);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load academy:ac_plasma_body shader", e);
        }
        renderType = RenderType.create("ac_plasma_body",
                DefaultVertexFormat.POSITION, VertexFormat.Mode.QUADS, 128, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(new RenderStateShard.ShaderStateShard(() -> shader))
                        .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .createCompositeState(false));
    }

    public static ShaderInstance shader() {
        ensure();
        return shader;
    }

    public static RenderType renderType() {
        ensure();
        return renderType;
    }
}
