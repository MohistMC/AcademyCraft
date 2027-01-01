package com.mohistmc.academy.client.effect;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.skill.ability.electromaster.ElectromasterHelper;
import com.mohistmc.academy.world.AcademySounds;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.12.2 MineDetect.HandlerEntity + HandlerRender 的客户端等价物：
 * 持续 100 tick，每 5 tick 以玩家为中心扫描一次矿石（上限 8400 格），
 * 渲染 0.85 大小的 mineview 纹理方块盒（关闭深度测试），颜色按挖掘等级区分，
 * alpha 随离扫描中心距离衰减（0.3 + (1 - dist/range*2.2)*0.7）。
 */
@EventBusSubscriber(modid = AcademyCraft.MODID, value = Dist.CLIENT)
public final class MineDetectView {

    private static final int LIFE = 100;
    private static final int SCAN_LIMIT = 8400;
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/effects/mineview.png");

    /** 旧 HandlerRender.colors：default / harvest 0-3 */
    private static final int[][] COLORS = {
            {115, 200, 227},
            {161, 181, 188},
            {87, 231, 248},
            {97, 204, 94},
            {235, 109, 84}
    };

    private record MineElem(int x, int y, int z, int level) {
    }

    private static final List<MineElem> elems = new ArrayList<>();

    private static boolean active;
    private static int ticks;
    private static float range;
    private static boolean advanced;
    private static double centerX, centerY, centerZ;

    private MineDetectView() {
    }

    public static void start(float rangeF, boolean advancedF) {
        active = true;
        ticks = 0;
        range = Math.min(rangeF, 28);
        advanced = advancedF;
        elems.clear();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            AcademySounds.playSound(player, AcademySounds.EM_MINEDETECT, 0.5f, 1.0f);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!active) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            active = false;
            return;
        }
        ticks++;
        if (ticks > LIFE) {
            active = false;
            elems.clear();
            return;
        }
        if (ticks == 1 || ticks % 5 == 0) {
            updateBlocks(mc.level, player);
        }
    }

    private static void updateBlocks(ClientLevel level, LocalPlayer player) {
        elems.clear();
        centerX = player.getX();
        centerY = player.getY();
        centerZ = player.getZ();
        int r = Mth.floor(range);
        BlockPos origin = player.blockPosition();
        int count = 0;
        for (int dx = -r; dx <= r && count < SCAN_LIMIT; dx++) {
            for (int dy = -r; dy <= r && count < SCAN_LIMIT; dy++) {
                for (int dz = -r; dz <= r && count < SCAN_LIMIT; dz++) {
                    if (dx * dx + dy * dy + dz * dz > range * range) continue;
                    BlockPos pos = origin.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(pos);
                    if (!ElectromasterHelper.isOreBlock(state)) continue;
                    elems.add(new MineElem(pos.getX(), pos.getY(), pos.getZ(),
                            ElectromasterHelper.mineDetectLevel(state, advanced)));
                    count++;
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!active || elems.isEmpty()) return;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;

        var camPos = event.getCamera().getPosition();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionColorTexLightmapShader);
        RenderSystem.setShaderTexture(0, TEXTURE);

        BufferBuilder bb = Tesselator.getInstance().begin(
                VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP);

        for (MineElem e : elems) {
            float alpha = calcAlpha(centerX - e.x, centerY - e.y, centerZ - e.z);
            int[] color = COLORS[Math.min(COLORS.length - 1, e.level)];
            int a = (int) (alpha * 255.0f);
            drawBox(bb, camPos, e.x, e.y, e.z, color[0], color[1], color[2], a);
        }
        BufferUploader.drawWithShader(bb.buildOrThrow());

        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    /** 旧 HandlerRender.calcAlpha：0.3 + (1 - len/range*2.2)*0.7，截断到 [0,1]。 */
    private static float calcAlpha(double dx, double dy, double dz) {
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        float jdg = (float) (1.0 - len / range * 2.2);
        return Mth.clamp(0.3f + jdg * 0.7f, 0.0f, 1.0f);
    }

    /** 旧 LegacyMeshUtils.createBoxWithUV(.05,.05,.05,.9,.9,.9)：六个面贴满纹理。 */
    private static void drawBox(BufferBuilder bb, Vec3 camPos,
                                int bx, int by, int bz,
                                int r, int g, int b, int a) {
        float x0 = bx + 0.05f - (float) camPos.x;
        float y0 = by + 0.05f - (float) camPos.y;
        float z0 = bz + 0.05f - (float) camPos.z;
        float x1 = bx + 0.9f - (float) camPos.x;
        float y1 = by + 0.9f - (float) camPos.y;
        float z1 = bz + 0.9f - (float) camPos.z;

        quad(bb, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, r, g, b, a); // -Z
        quad(bb, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, r, g, b, a); // +Z
        quad(bb, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, r, g, b, a); // -Y
        quad(bb, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, r, g, b, a); // +Y
        quad(bb, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, r, g, b, a); // -X
        quad(bb, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, r, g, b, a); // +X
    }

    private static void quad(BufferBuilder bb,
                             float ax, float ay, float az,
                             float bx2, float by2, float bz2,
                             float cx, float cy, float cz,
                             float dx, float dy, float dz,
                             int r, int g, int b, int a) {
        float[][] uvs = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};
        float[][] vs = {{ax, ay, az}, {bx2, by2, bz2}, {cx, cy, cz}, {dx, dy, dz}};
        for (int i = 0; i < 4; i++) {
            bb.addVertex(vs[i][0], vs[i][1], vs[i][2])
                    .setColor(r, g, b, a)
                    .setUv(uvs[i][0], uvs[i][1])
                    .setLight(0xF000F0);
        }
    }
}
