package com.mohistmc.academy.client.render;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * 1.12.2 RendererRayComposite 的材质与几何参数：
 * 三段光晕纹理带 + 内外两层实心圆柱（含抛物面端头）。
 */
public record RayAppearance(
        ResourceLocation blendIn,
        ResourceLocation tile,
        ResourceLocation blendOut,
        float glowWidth,
        float glowAlpha,
        float inWidth,
        float inR, float inG, float inB, float inA,
        float outWidth,
        float outR, float outG, float outB, float outA,
        double headFixIn,
        double glowStartFix,
        double glowEndFix,
        double alpha,
        double widthFactor,
        boolean viewOptimize,
        Vec3 handOffset,
        Vec3 firstPersonUp
) {
    public static ResourceLocation[] rayTextures(String name) {
        return new ResourceLocation[] {
                ResourceLocation.fromNamespaceAndPath("academy", "textures/effects/" + name + "/blend_in.png"),
                ResourceLocation.fromNamespaceAndPath("academy", "textures/effects/" + name + "/tile.png"),
                ResourceLocation.fromNamespaceAndPath("academy", "textures/effects/" + name + "/blend_out.png")
        };
    }

    public static RayAppearance of(String name, float glowWidth, float glowAlpha,
                                   float inWidth, int inR, int inG, int inB, int inA,
                                   float outWidth, int outR, int outG, int outB, int outA) {
        ResourceLocation[] t = rayTextures(name);
        return new RayAppearance(t[0], t[1], t[2],
                glowWidth, glowAlpha,
                inWidth, inR / 255f, inG / 255f, inB / 255f, inA / 255f,
                outWidth, outR / 255f, outG / 255f, outB / 255f, outA / 255f,
                0.98, 0.0, 0.0, 1.0, 1.0, false, Vec3.ZERO, null);
    }

    public RayAppearance withTime(double alpha, double widthFactor) {
        return new RayAppearance(blendIn, tile, blendOut,
                glowWidth, glowAlpha, inWidth, inR, inG, inB, inA,
                outWidth, outR, outG, outB, outA,
                headFixIn, glowStartFix, glowEndFix, alpha, widthFactor,
                viewOptimize, handOffset, firstPersonUp);
    }

    public RayAppearance withViewOffset(boolean vo, Vec3 offset, Vec3 fpUp) {
        return new RayAppearance(blendIn, tile, blendOut,
                glowWidth, glowAlpha, inWidth, inR, inG, inB, inA,
                outWidth, outR, outG, outB, outA,
                headFixIn, glowStartFix, glowEndFix, alpha, widthFactor,
                vo, offset, fpUp);
    }

    public RayAppearance withFixes(double startFix, double endFix, double headFix, float glowW) {
        return new RayAppearance(blendIn, tile, blendOut,
                glowW, glowAlpha, inWidth, inR, inG, inB, inA,
                outWidth, outR, outG, outB, outA,
                headFix, startFix, endFix, alpha, widthFactor,
                viewOptimize, handOffset, firstPersonUp);
    }
}
