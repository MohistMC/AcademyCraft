package com.mohistmc.academy.client.gui;

import cn.lambdalib2.auxgui.AuxGui;
import cn.lambdalib2.auxgui.AuxGuiHandler;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

/**
 * 1.12.2 CPBar port: 964x147 canvas at scale 0.2, right aligned 12px from top/right.
 * Mirrors CPBar.drawCPBar quad (angled left edge), cpbar_cp.frag icon alpha punch,
 * drawNormal OL mask strip and the 200ms blend in/out.
 */
@OnlyIn(Dist.CLIENT)
public class CPBarOverlay extends AuxGui {
    public static final CPBarOverlay INSTANCE = new CPBarOverlay();
    static { AuxGuiHandler.register(INSTANCE); }

    private static final float WIDTH = 964;
    private static final float HEIGHT = 147;
    private static final float SCALE = 0.2f;
    private static final int MARGIN_RIGHT = 12;
    private static final int MARGIN_TOP = 12;
    private static final float TW = 964;
    private static final float TH = 147;

    // OL strip in drawNormal (1.12.2 X0=0, Y0=21, WIDTH=943, HEIGHT=104)
    private static final float OL_X0 = 0, OL_Y0 = 21, OL_W = 943, OL_H = 104;
    // CP bar (1.12.2 X0=47, Y0=30, WIDTH=883, HEIGHT=84)
    private static final float CP_X0 = 47, CP_Y0 = 30, CP_W = 883, CP_H = 84;
    /** CPBar.OFF = 103 * sin(44°) */
    private static final float CP_CUT = (float) (103 * Math.sin(Math.toRadians(44.0)));
    // cpbar_cp.frag icon punch region
    private static final int ICON_X = 857, ICON_Y = 43, ICON_SIZE = 65;

    private static final float CP_BALANCE_SPEED = 2.0f, O_BALANCE_SPEED = 2.0f;
    private static final long BLENDIN_TIME = 200L;

    private static final ResourceLocation TEX_BACK_NORMAL =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/cpbar/back_normal.png");
    private static final ResourceLocation TEX_BACK_OVERLOAD =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/cpbar/back_overload.png");
    private static final ResourceLocation TEX_CP =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/cpbar/cp.png");
    private static final ResourceLocation TEX_FRONT_OVERLOAD =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/cpbar/front_overload.png");
    private static final ResourceLocation TEX_OVERLOAD_HIGHLIGHT =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/cpbar/highlight_overload.png");
    private static final ResourceLocation TEX_MASK =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/cpbar/mask.png");

    /** CP 条颜色渐变：红 → 橙 → 白 (0xfff06767 / 0xffffae44 / 0xffffffff) */
    private static final float[][] CP_COLORS = {
            {0.0f, 0xf0 / 255f, 0x67 / 255f, 0x67 / 255f, 1.0f},
            {0.35f, 0xff / 255f, 0xae / 255f, 0x44 / 255f, 1.0f},
            {1.0f, 1.0f, 1.0f, 1.0f, 1.0f},
    };
    /** OL 条颜色渐变 (0x0Adfdfdf / 0x23f0d49d / 0x50f56464): alpha 参与乘色 */
    private static final float[][] OL_COLORS = {
            {0.0f, 0xdf / 255f, 0xdf / 255f, 0xdf / 255f, 0x0a / 255f},
            {0.55f, 0xf0 / 255f, 0xd4 / 255f, 0x9d / 255f, 0x23 / 255f},
            {1.0f, 0xf5 / 255f, 0x64 / 255f, 0x64 / 255f, 0x50 / 255f},
    };

    // Per-category cp texture with the category icon punched out (cpbar_cp.frag).
    private static final Map<String, ResourceLocation> PUNCHED_CP = new HashMap<>();
    private static final Map<String, DynamicTexture> PUNCHED_CP_TEX = new HashMap<>();

    // Frame state (1.12.2 CPBar fields)
    private static boolean lastFrameActive;
    private static long lastDrawTime;
    private static long showTime;
    private static float mAlpha;
    private static float bufferedCP;
    private static float bufferedOverload;

    public void draw(GuiGraphics graphics, int w, int h, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || mc.options.hideGui) return;

        HudLayoutConfig.Element layout = HudLayoutConfig.get("cpbar");
        if (!layout.enabled) return;

        PlayerAbilityData data = mc.player.getData(AcademyAttachments.PLAYER_ABILITY);
        if (!data.hasAbility()) {
            lastFrameActive = false;
            mAlpha = 0;
            return;
        }

        boolean active = data.isAbilityActive();
        long time = System.currentTimeMillis();
        if (!lastFrameActive && active) {
            showTime = time;
        }
        long deltaTime = Math.min(100L, time - lastDrawTime);
        mAlpha = (time - showTime < BLENDIN_TIME)
                ? (float) (time - showTime) / BLENDIN_TIME
                : (active ? 1.0f : Math.max(0.0f, 1 - (time - lastDrawTime) / 200.0f));

        float poverload = mAlpha > 0 ? data.getCurrentOverload() / Math.max(1e-4f, data.getMaxOverload()) : 0;
        bufferedOverload = balance(bufferedOverload, poverload, deltaTime * 1E-3f * O_BALANCE_SPEED);
        float pcp = mAlpha > 0 ? data.getCurrentCp() / data.getMaxCp() : 0;
        bufferedCP = balance(bufferedCP, pcp, deltaTime * 1E-3f * CP_BALANCE_SPEED);

        if (mAlpha > 0) {
            float hudW = WIDTH * SCALE;
            float hudX = w - hudW - MARGIN_RIGHT + layout.offsetX;
            float hudY = MARGIN_TOP + layout.offsetY;

            graphics.pose().pushPose();
            graphics.pose().translate(hudX, hudY, 0);
            graphics.pose().scale(SCALE, SCALE, 1.0f);

            boolean overloaded = data.getMaxOverload() > 0
                    && data.getCurrentOverload() >= data.getMaxOverload();
            if (!overloaded) {
                drawNormal(graphics, bufferedOverload);
                boolean low = data.isInterfered();
                drawCPBar(graphics, data, bufferedCP, low);
            } else {
                drawOverload(graphics, time);
            }

            graphics.pose().popPose();
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        }

        if (active) {
            lastDrawTime = time;
        }
        lastFrameActive = active;
    }

    /** 1.12.2 CPBar.drawNormal: back_normal (alpha 0.8*mAlpha) + mask.png OL strip. */
    private static void drawNormal(GuiGraphics g, float overload) {
        drawQuad(g, TEX_BACK_NORMAL, 0, 0, WIDTH, HEIGHT,
                0, 0, 1, 1, 1, 1, 1, 0.8f * mAlpha);

        float len = overload * OL_W;
        if (len <= 0.01f) return;
        float[] col = autoLerp(OL_COLORS, overload);
        float x = OL_X0 + OL_W - len;
        // subHud(): UV equals widget coordinates in the 964x147 canvas
        drawQuad(g, TEX_MASK, x, OL_Y0, OL_X0 + OL_W, OL_Y0 + OL_H,
                x / TW, OL_Y0 / TH, (OL_X0 + OL_W) / TW, (OL_Y0 + OL_H) / TH,
                col[1], col[2], col[3], col[4]);
    }

    /**
     * 1.12.2 CPBar.drawCPBar: cut-angle quad [top-left → bottom-left shifted by OFF → right-bottom → right-top],
     * UV = canvas position / 964x147; color = autoLerp(cpColors, prog); icon hole via punched cp texture.
     */
    private static void drawCPBar(GuiGraphics g, PlayerAbilityData data, float prog, boolean cantuse) {
        float alpha = cantuse ? 0.3f : 1.0f;
        float[] col = autoLerp(CP_COLORS, prog);
        float p = 0.16f + prog * 0.8f;
        float len = CP_W * p;
        float len2 = len - CP_CUT;
        float x0 = CP_X0 + (CP_W - len);
        float x1 = CP_X0 + (CP_W - len2);
        float x2 = CP_X0 + CP_W;
        float y0 = CP_Y0, y1 = CP_Y0 + CP_H;

        ResourceLocation tex = cpTexture(data);
        RenderSystem.setShaderTexture(0, tex);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);

        Matrix4f matrix = g.pose().last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        bb.addVertex(matrix, x0, y0, 0).setUv(x0 / TW, y0 / TH).setColor(col[1], col[2], col[3], col[4] * alpha);
        bb.addVertex(matrix, x1, y1, 0).setUv(x1 / TW, y1 / TH).setColor(col[1], col[2], col[3], col[4] * alpha);
        bb.addVertex(matrix, x2, y1, 0).setUv(x2 / TW, y1 / TH).setColor(col[1], col[2], col[3], col[4] * alpha);
        bb.addVertex(matrix, x2, y0, 0).setUv(x2 / TW, y0 / TH).setColor(col[1], col[2], col[3], col[4] * alpha);
        BufferUploader.drawWithShader(bb.buildOrThrow());
    }

    /** 1.12.2 CPBar.drawOverload (shader animation approximated by static front_overload). */
    private static void drawOverload(GuiGraphics g, long time) {
        drawQuad(g, TEX_BACK_OVERLOAD, 0, 0, WIDTH, HEIGHT,
                0, 0, 1, 1, 1, 1, 1, 0.8f * mAlpha);
        // front_overload: HudUtils.rect(30, 0, 0, 0, 914, 147, 914, 147) -> stretched full texture
        drawQuad(g, TEX_FRONT_OVERLOAD, 30, 0, WIDTH - 20, HEIGHT,
                0, 0, 1, 1, 1, 1, 1, mAlpha);
        float hi = 0.3f + 0.35f * ((float) Math.sin(time / 200.0) + 1f);
        drawQuad(g, TEX_OVERLOAD_HIGHLIGHT, 0, 0, WIDTH, HEIGHT,
                0, 0, 1, 1, 1, 1, 1, mAlpha * hi);
    }

    /** Immediate textured quad in the current pose matrix, matching GuiGraphics.innerBlit. */
    private static void drawQuad(GuiGraphics g, ResourceLocation texture,
                                 float x1, float y1, float x2, float y2,
                                 float u1, float v1, float u2, float v2,
                                 float r, float gr, float b, float a) {
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        Matrix4f matrix = g.pose().last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        bb.addVertex(matrix, x1, y1, 0).setUv(u1, v1).setColor(r, gr, b, a);
        bb.addVertex(matrix, x1, y2, 0).setUv(u1, v2).setColor(r, gr, b, a);
        bb.addVertex(matrix, x2, y2, 0).setUv(u2, v2).setColor(r, gr, b, a);
        bb.addVertex(matrix, x2, y1, 0).setUv(u2, v1).setColor(r, gr, b, a);
        BufferUploader.drawWithShader(bb.buildOrThrow());
    }

    /** Builds cp.png with the category icon alpha punched out (cpbar_cp.frag maskColor). */
    private static ResourceLocation cpTexture(PlayerAbilityData data) {
        if (data.getCurrentAbility() == null) return TEX_CP;
        String id = data.getCurrentAbility().id();
        ResourceLocation loc = PUNCHED_CP.get(id);
        if (loc != null && Minecraft.getInstance().getTextureManager().getTexture(loc, null) == PUNCHED_CP_TEX.get(id)) {
            return loc;
        }
        ResourceLocation iconLoc = data.getCurrentAbility().getOverlayIcon();
        Minecraft mc = Minecraft.getInstance();
        Optional<Resource> baseRes = mc.getResourceManager().getResource(TEX_CP);
        Optional<Resource> iconRes = mc.getResourceManager().getResource(iconLoc);
        if (baseRes.isEmpty() || iconRes.isEmpty()) return TEX_CP;
        NativeImage base = null;
        NativeImage icon = null;
        try (InputStream in1 = baseRes.get().open(); InputStream in2 = iconRes.get().open()) {
            base = NativeImage.read(in1);
            icon = NativeImage.read(in2);
            int iw = icon.getWidth(), ih = icon.getHeight();
            for (int py = 0; py < ICON_SIZE; py++) {
                int ty = ICON_Y + py;
                if (ty >= base.getHeight()) break;
                int sy = Math.min(ih - 1, py * ih / ICON_SIZE);
                for (int px = 0; px < ICON_SIZE; px++) {
                    int tx = ICON_X + px;
                    if (tx >= base.getWidth()) break;
                    int sx = Math.min(iw - 1, px * iw / ICON_SIZE);
                    int ia = (icon.getPixelRGBA(sx, sy) >>> 24) & 0xFF;
                    if (ia == 0) continue;
                    int c = base.getPixelRGBA(tx, ty);
                    int ba = (c >>> 24) & 0xFF;
                    int na = ba * (255 - ia) / 255;
                    base.setPixelRGBA(tx, ty, (na << 24) | (c & 0x00FFFFFF));
                }
            }
            DynamicTexture tex = new DynamicTexture(base);
            base = null; // owned by DynamicTexture now
            ResourceLocation newLoc = ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "cpbar/" + id);
            mc.getTextureManager().register(newLoc, tex);
            PUNCHED_CP.put(id, newLoc);
            PUNCHED_CP_TEX.put(id, tex);
            return newLoc;
        } catch (Exception e) {
            return TEX_CP;
        } finally {
            if (icon != null) icon.close();
            if (base != null) base.close();
        }
    }

    private static float balance(float from, float to, float max) {
        float delta = to - from;
        delta = Math.signum(delta) * Math.min(max, Math.abs(delta));
        return from + delta;
    }

    /** 渐变颜色插值: {prog, r, g, b, a} */
    private static float[] autoLerp(float[][] list, float prog) {
        for (int i = 0; i < list.length; i++) {
            if (list[i][0] >= prog) {
                if (i == 0) return list[0];
                float[] last = list[i - 1];
                float f = (prog - last[0]) / (list[i][0] - last[0]);
                return new float[]{
                        0, lerp(last[1], list[i][1], f), lerp(last[2], list[i][2], f),
                        lerp(last[3], list[i][3], f), lerp(last[4], list[i][4], f)};
            }
        }
        return list[list.length - 1];
    }

    private static float lerp(float a, float b, float f) {
        return a + (b - a) * f;
    }
}
