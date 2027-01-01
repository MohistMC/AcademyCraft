package com.mohistmc.academy.client.ui;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 1.12.2 CGUI XML defaults and texture mapping shared by the DSL builder. */
@OnlyIn(Dist.CLIENT)
public final class UiDefaults {

    public static final int WHITE = 0xFFFFFFFF;
    public static final int TRANSPARENT = 0x00000000;
    public static final int PROGRESS_COLOR = 0xFF00BCD4;
    public static final double Z_LEVEL = 0;
    public static final double SCALE = 1.0;
    public static final double UPPER = 1.0;
    public static final float FONT_SIZE = 10;
    public static final String FONT = "default";
    public static final String ALIGN_LEFT = "LEFT";
    public static final String ALIGN_CENTER = "CENTER";
    public static final String ALIGN_RIGHT = "RIGHT";
    public static final String VALIGN_TOP = "TOP";
    public static final String VALIGN_BOTTOM = "BOTTOM";
    public static final String DIR_RIGHT = "RIGHT";
    public static final String AXIS_Y = "y";

    /** 1.12.2 CGUI fallback texture for null placeholders and old namespaces. */
    public static final ResourceLocation MISSING =
            ResourceLocation.fromNamespaceAndPath("academy", "textures/guis/cgui/missing.png");

    private UiDefaults() {}

    public static int argb(int red, int green, int blue, int alpha) {
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    /** Same mapping as 1.12.2 CGUI: null placeholders and old namespaces fall back to missing.png. */
    public static ResourceLocation texture(String raw) {
        if (raw == null || raw.isEmpty() || raw.endsWith("<null>")) return null;
        if (raw.contains("null") || raw.startsWith("lambdalib:") || raw.startsWith("liutils:")) return MISSING;
        String path = raw.replaceFirst("^academy:", "");
        return ResourceLocation.fromNamespaceAndPath("academy", path);
    }
}
