package com.mohistmc.academy.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.OptionalDouble;

/**
 * 按 1.12.2 特效实体的 GL 混合/剔除/深度状态构建的 1.21.1 RenderType 集合。
 * 特效实体统一在透明通道绘制：开启混合、关闭面剔除、仅写颜色不写深度。
 */
public final class ACRenderTypes {

    private static final RenderStateShard.ShaderStateShard TEX_COLOR_SHADER =
            new RenderStateShard.ShaderStateShard(GameRenderer::getPositionTexColorShader);

    private ACRenderTypes() {}

    private static RenderType.CompositeState.CompositeStateBuilder base() {
        return RenderType.CompositeState.builder()
                .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                .setCullState(RenderStateShard.NO_CULL)
                .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                .setWriteMaskState(RenderStateShard.COLOR_WRITE);
    }

    private static RenderType textured(String name, ResourceLocation tex, boolean mipmap) {
        return RenderType.create(name,
                DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS, 2048, false, true,
                base().setShaderState(TEX_COLOR_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(tex, mipmap, false))
                        .createCompositeState(false));
    }

    /** 射线三段光晕纹理带（blend_in / tile / blend_out）。 */
    public static RenderType rayGlow(ResourceLocation tex) {
        return textured("ac_ray_glow", tex, false);
    }

    /** 电弧/环绕弧（与 1.12.2 光照贴图着色一致）。 */
    public static RenderType arc(ResourceLocation tex, boolean depthWrite) {
        return RenderType.create(depthWrite ? "ac_arc" : "ac_arc_no_depth_write",
                DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                VertexFormat.Mode.QUADS, 2048, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.POSITION_COLOR_TEX_LIGHTMAP_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                        .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                        .setLightmapState(RenderStateShard.LIGHTMAP)
                        .setWriteMaskState(depthWrite
                                ? RenderStateShard.COLOR_DEPTH_WRITE
                                : RenderStateShard.COLOR_WRITE)
                        .createCompositeState(false));
    }

    /** 射线实心圆柱与抛物线端头（无纹理纯色顶点）。 */
    public static RenderType rayCylinder() {
        return RenderType.create("ac_ray_cylinder",
                DefaultVertexFormat.POSITION_COLOR,
                VertexFormat.Mode.QUADS, 2048, false, true,
                base().setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                        .createCompositeState(false));
    }

    /** 波纹标记与地面法阵：关闭深度测试以贴合地面。 */
    public static RenderType rippleMark(ResourceLocation tex) {
        return RenderType.create("ac_ripple_mark",
                DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS, 256, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(TEX_COLOR_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                        .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .createCompositeState(false));
    }

    /** 1.12.2 RenderDiamondShield 四棱锥网格：关闭深度测试、不受光照。 */
    public static RenderType diamondShield(ResourceLocation tex) {
        return RenderType.create("ac_diamond_shield",
                DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.TRIANGLES, 96, false, true,
                base().setShaderState(TEX_COLOR_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                        .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                        .createCompositeState(false));
    }

    /** 龙卷风环带：Alpha 叠加。 */
    public static RenderType tornado(ResourceLocation tex, boolean additive) {
        return RenderType.create(additive ? "ac_tornado_glow" : "ac_tornado",
                DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS, 4096, false, false,
                RenderType.CompositeState.builder()
                        .setShaderState(TEX_COLOR_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                        .setTransparencyState(additive
                                ? RenderStateShard.ADDITIVE_TRANSPARENCY
                                : RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .createCompositeState(false));
    }

    /** 通用追加混合光晕（护盾、能量球、闪光）。 */
    public static RenderType additiveGlow(ResourceLocation tex) {
        return RenderType.create("ac_additive_glow",
                DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS, 1024, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(TEX_COLOR_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                        .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .createCompositeState(false));
    }

    /** 手持序列帧特效：光照贴图、关闭深度测试、保留 alpha（1.12.2 RailgunHandEffect）。 */
    public static RenderType handBurst(ResourceLocation tex) {
        return RenderType.create("ac_hand_burst",
                DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                VertexFormat.Mode.QUADS, 256, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.POSITION_COLOR_TEX_LIGHTMAP_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                        .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                        .setLightmapState(RenderStateShard.LIGHTMAP)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .createCompositeState(false));
    }

    /** 传送落点人形预览：7 帧序列、关闭深度测试与光照（1.12.2 MarkRender）。 */
    public static RenderType tpMark(ResourceLocation tex) {
        return RenderType.create("ac_tp_mark",
                DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                VertexFormat.Mode.TRIANGLES, 1536, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.POSITION_COLOR_TEX_LIGHTMAP_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                        .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                        .setLightmapState(RenderStateShard.LIGHTMAP)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .createCompositeState(false));
    }

    /** 1.12.2 RenderMarker：8 角×3 轴角标线，线宽 3、无纹理、可选穿透深度。 */
    public static RenderType markerLine(boolean ignoreDepth) {
        return RenderType.create(ignoreDepth ? "ac_marker_xray" : "ac_marker",
                DefaultVertexFormat.POSITION_COLOR,
                VertexFormat.Mode.LINES, 128, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                        .setTextureState(RenderStateShard.NO_TEXTURE)
                        .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setDepthTestState(ignoreDepth
                                ? RenderStateShard.NO_DEPTH_TEST : RenderStateShard.LEQUAL_DEPTH_TEST)
                        .setLineState(new RenderStateShard.LineStateShard(OptionalDouble.of(3.0)))
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .createCompositeState(false));
    }

    /** 1.12.2 EntityBloodSplash / RenderIcon：红色调制序列帧，仅写颜色不写深度。 */
    public static RenderType bloodSplash(ResourceLocation tex) {
        return textured("ac_blood_splash", tex, false);
    }

    /** 1.12.2 ParabolaRenderer 抛物线预览带：透明混合、关闭剔除、保留深度测试。 */
    public static RenderType parabola(ResourceLocation tex) {
        return textured("ac_parabola", tex, false);
    }

    /** 1.12.2 BloodSprayRenderer：静态血花喷溅公告牌，关闭面剔除、仅写颜色。 */
    public static RenderType bloodSpray(ResourceLocation tex) {
        return textured("ac_blood_spray", tex, false);
    }

    /** 1.12.2 SmokeEffectRenderer：4 帧烟雾图集，透明混合、关闭剔除与 alpha 测试。 */
    public static RenderType smoke(ResourceLocation tex) {
        return textured("ac_smoke", tex, false);
    }

    /** 1.12.2 WaveEffectRenderer 波纹环：关闭深度测试与剔除。 */
    public static RenderType wave(ResourceLocation tex) {
        return RenderType.create("ac_wave",
                DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS, 256, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(TEX_COLOR_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                        .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .createCompositeState(false));
    }
}
