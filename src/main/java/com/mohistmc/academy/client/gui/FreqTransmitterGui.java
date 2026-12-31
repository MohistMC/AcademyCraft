package com.mohistmc.academy.client.gui;

import cn.lambdalib2.auxgui.AuxGui;
import cn.lambdalib2.auxgui.AuxGuiHandler;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.energy.api.block.IWirelessGenerator;
import com.mohistmc.academy.energy.api.block.IWirelessMatrix;
import com.mohistmc.academy.energy.api.block.IWirelessNode;
import com.mohistmc.academy.energy.api.block.IWirelessTile;
import com.mohistmc.academy.energy.api.block.IWirelessUser;
import com.mohistmc.academy.network.FreqTransmitterRequestPacket;
import com.mohistmc.academy.world.block.IDevSubStructure;
import com.mohistmc.academy.world.block.MatrixSubBlock;
import com.mohistmc.academy.world.block.WindGenBase;
import com.mohistmc.academy.world.block.WindGenBaseSubBlock;
import com.mohistmc.academy.world.block.WindGenFan;
import com.mohistmc.academy.world.block.WindGenMain;
import com.mohistmc.academy.world.block.WindGenPillar;
import com.mohistmc.academy.world.block.entity.MatrixSubBlockEntity;
import cn.lambdalib2.cgui.CGuiScreen;
import com.mohistmc.academy.world.block.entity.WindGenBaseBlockEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** 1.12.2 FreqTransmitterUI: HUD state machine for linking matrix / node / wireless users. */
@OnlyIn(Dist.CLIENT)
public class FreqTransmitterGui extends AuxGui {

    private static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "textures/guis/apps/freq_transmitter/icon.png");
    private static final ResourceLocation GLOW_LEFT = glow("left");
    private static final ResourceLocation GLOW_RIGHT = glow("right");
    private static final ResourceLocation GLOW_UP = glow("up");
    private static final ResourceLocation GLOW_DOWN = glow("down");
    private static final ResourceLocation GLOW_RU = glow("ru");
    private static final ResourceLocation GLOW_RD = glow("rd");
    private static final ResourceLocation GLOW_LU = glow("lu");
    private static final ResourceLocation GLOW_LD = glow("ld");

    private static final int BG_COLOR = 0x77272727;
    private static final float FONT_SCALE = 10f / 9f;

    private static FreqTransmitterGui active;

    private final Minecraft mc;
    private final Level world;
    private State current;
    private FreqInputScreen inputScreen;
    private boolean disposed;
    private int nextRequestId = 1;
    private int pendingId = -1;
    private BiConsumer<Boolean, String> pendingCallback;

    private FreqTransmitterGui() {
        this.mc = Minecraft.getInstance();
        this.world = mc.level;
        NeoForge.EVENT_BUS.register(this);
        setState(new StateStart());
    }

    public static void open(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        if (active != null) active.dispose();
        if (mc.screen != null) mc.setScreen(null);
        active = new FreqTransmitterGui();
        AuxGuiHandler.register(active);
    }

    public static boolean isActive() {
        return active != null && !active.disposed;
    }

    public static void handleResponse(int requestId, boolean success, String data) {
        if (active == null || active.disposed) return;
        active.onResponse(requestId, success, data);
    }

    private void onResponse(int requestId, boolean success, String data) {
        if (requestId != pendingId) return;
        BiConsumer<Boolean, String> callback = pendingCallback;
        pendingId = -1;
        pendingCallback = null;
        if (callback != null) callback.accept(success, data);
    }

    private void request(String action, BlockPos pos, BlockPos target, String password,
                         BiConsumer<Boolean, String> callback) {
        int id = nextRequestId++;
        pendingId = id;
        pendingCallback = callback;
        PacketDistributor.sendToServer(new FreqTransmitterRequestPacket(
                id, action, pos, target, password == null ? "" : password));
    }

    private void setState(State next) {
        if (disposed) return;
        if (next == null) {
            dispose();
            return;
        }
        pendingId = -1;
        pendingCallback = null;
        if (current != null && current.handlesKey && !next.handlesKey) closeInputScreen();
        current = next;
        if (next.handlesKey && inputScreen == null) openInputScreen();
    }

    public void dispose() {
        if (disposed) return;
        disposed = true;
        closeInputScreen();
        NeoForge.EVENT_BUS.unregister(this);
        AuxGuiHandler.unregister(this);
        if (active == this) active = null;
    }

    private void returnToTerminal() {
        dispose();
        Minecraft.getInstance().setScreen(new DataTerminalGui());
    }

    private void openInputScreen() {
        visible = false;
        FreqInputScreen screen = new FreqInputScreen(this);
        inputScreen = screen;
        mc.setScreen(screen);
    }

    private void closeInputScreen() {
        FreqInputScreen screen = inputScreen;
        inputScreen = null;
        if (screen != null && mc.screen == screen) mc.setScreen(null);
        visible = true;
    }

    private static ResourceLocation glow(String name) {
        return ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/glow_" + name + ".png");
    }

    private static String local(String key) {
        return Component.translatable("item.academy.app_freq_transmitter." + key).getString();
    }

    private static boolean isAllowedChar(char ch) {
        return ch >= 32 && ch != 127 && ch != 167;
    }

    // ==================== Rendering ====================

    @Override
    public void draw(GuiGraphics graphics, int screenWidth, int screenHeight, float partialTick) {
        drawHud(graphics, screenWidth, screenHeight);
    }

    private void drawHud(GuiGraphics graphics, int screenWidth, int screenHeight) {
        if (disposed || current == null) return;
        Font font = mc.font;

        // 1.12.2 top-left app label: 15,15 + 30x18 box with app icon and name (FontOption 10).
        String name = Component.translatable("item.academy.app_freq_transmitter").getString();
        double textLen = font.width(name) * FONT_SCALE;
        graphics.pose().pushPose();
        graphics.pose().translate(15, 15, 0);
        drawBox(graphics, 0, 0, 30 + textLen, 18);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(1f, 1f, 1f, 1f);
        graphics.blit(ICON, 2, 0, 0, 0, 18, 18, 18, 18);
        drawText(graphics, font, name, 24, 4, 0xFFFFFFFF);
        graphics.pose().popPose();

        current.handleDraw(graphics, font, screenWidth, screenHeight);

        long dt = current.getDeltaTime();
        if (dt > current.timeout) {
            setState(new StateNotifyAndQuit("st"));
        }
    }

    private static void drawBox(GuiGraphics graphics, double x, double y, double width, double height) {
        graphics.fill((int) Math.floor(x), (int) Math.floor(y),
                (int) Math.ceil(x + width), (int) Math.ceil(y + height), BG_COLOR);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(1f, 1f, 1f, 0xAA / 255f);
        float s = 1f;
        glowQuad(graphics, GLOW_LEFT, x - s, y, s, height);
        glowQuad(graphics, GLOW_RIGHT, x + width, y, s, height);
        glowQuad(graphics, GLOW_UP, x, y - s, width, s);
        glowQuad(graphics, GLOW_DOWN, x, y + height, width, s);
        glowQuad(graphics, GLOW_RU, x + width, y - s, s, s);
        glowQuad(graphics, GLOW_RD, x + width, y + height, s, s);
        glowQuad(graphics, GLOW_LU, x - s, y - s, s, s);
        glowQuad(graphics, GLOW_LD, x - s, y + height, s, s);
        graphics.setColor(1f, 1f, 1f, 1f);
    }

    private static void glowQuad(GuiGraphics graphics, ResourceLocation tex,
                                 double x, double y, double width, double height) {
        graphics.blit(tex, (int) Math.round(x), (int) Math.round(y),
                Math.max(1, (int) Math.round(width)), Math.max(1, (int) Math.round(height)),
                0f, 0f, 32, 32, 32, 32);
    }

    private static void drawText(GuiGraphics graphics, Font font, String text, double x, double y, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate((float) x, (float) y, 0);
        graphics.pose().scale(FONT_SCALE, FONT_SCALE, 1f);
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    private static List<String> wrap(Font font, String text, float maxWidth) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\n", -1)) {
            if (paragraph.isEmpty()) {
                lines.add("");
                continue;
            }
            StringBuilder line = new StringBuilder();
            for (int i = 0; i < paragraph.length(); i++) {
                char c = paragraph.charAt(i);
                String candidate = line.toString() + c;
                if (font.width(candidate) * FONT_SCALE > maxWidth && line.length() > 0) {
                    int space = line.lastIndexOf(" ");
                    if (space > 0 && c != ' ') {
                        String head = line.substring(0, space);
                        String tail = line.substring(space + 1);
                        lines.add(head);
                        line.setLength(0);
                        line.append(tail).append(c);
                    } else {
                        lines.add(line.toString());
                        line.setLength(0);
                        line.append(c);
                    }
                } else {
                    line.append(c);
                }
            }
            if (line.length() > 0) lines.add(line.toString());
        }
        return lines;
    }

    private void drawTextBox(GuiGraphics graphics, Font font, String str, float x, float y) {
        final float trimLength = 120f;
        final int margin = 5;
        List<String> lines = wrap(font, str, trimLength);
        float maxW = 0;
        for (String line : lines) maxW = Math.max(maxW, font.width(line) * FONT_SCALE);
        float height = lines.size() * 10f;
        drawBox(graphics, x, y, margin * 2 + maxW + 25, margin * 2 + height);
        for (int i = 0; i < lines.size(); i++) {
            drawText(graphics, font, lines.get(i), x + margin, y + margin + i * 10f, 0xFFFFFFFF);
        }
    }

    // ==================== World / input events ====================

    @SubscribeEvent
    public void onMouseButton(InputEvent.MouseButton.Pre event) {
        if (disposed || current == null) return;
        if (event.getButton() != GLFW.GLFW_MOUSE_BUTTON_RIGHT) return;
        event.setCanceled(true);
        if (event.getAction() == GLFW.GLFW_PRESS) {
            current.handleClicking(traceBlock());
        }
    }

    @SubscribeEvent
    public void onScreenOpening(ScreenEvent.Opening event) {
        if (disposed || inputScreen != null) return;
        if (event.getNewScreen() instanceof PauseScreen) {
            event.setCanceled(true);
            returnToTerminal();
        }
    }

    private BlockHitResult traceBlock() {
        if (mc.player == null || world == null) return null;
        Vec3 start = mc.player.getEyePosition();
        Vec3 end = start.add(mc.player.getViewVector(1f).scale(4.0));
        BlockHitResult hit = world.clip(new ClipContext(start, end,
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
        return hit.getType() == HitResult.Type.BLOCK ? hit : null;
    }

    /** 1.12.2 BlockMulti.getOriginTile + wireless tile lookup. */
    private static BlockEntity resolveTile(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof IDevSubStructure sub && sub.getMainPos() != null) {
            BlockEntity main = level.getBlockEntity(sub.getMainPos());
            if (main != null) be = main;
        }
        if (be instanceof IWirelessTile) return be;

        Block block = level.getBlockState(pos).getBlock();
        if (be instanceof MatrixSubBlockEntity || block instanceof MatrixSubBlock) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockEntity near = level.getBlockEntity(pos.offset(dx, 0, dz));
                    if (near instanceof IWirelessMatrix) return near;
                }
            }
            return null;
        }
        if (block instanceof WindGenBase || block instanceof WindGenBaseSubBlock
                || block instanceof WindGenPillar || block instanceof WindGenMain
                || block instanceof WindGenFan) {
            BlockPos p = pos;
            for (int i = 0; i < 16; i++, p = p.below()) {
                BlockEntity lower = level.getBlockEntity(p);
                if (lower instanceof WindGenBaseBlockEntity || lower instanceof IWirelessGenerator) return lower;
            }
        }
        return be;
    }

    private static BlockPos posOf(Object tile) {
        return tile instanceof BlockEntity be ? be.getBlockPos() : null;
    }

    // ==================== States ====================

    private abstract class State {
        boolean handlesKey;
        final long createTime = System.currentTimeMillis();
        long timeout = 20000;

        State(boolean handlesKey) {
            this.handlesKey = handlesKey;
        }

        abstract void handleDraw(GuiGraphics graphics, Font font, float w, float h);

        abstract void handleClicking(BlockHitResult result);

        void handleKeyInput(char ch, int kid) {}

        final long getDeltaTime() {
            return System.currentTimeMillis() - createTime;
        }

        final void startTransmitting() {
            timeout = 3000;
        }
    }

    private class StateNotify extends State {
        final String key;

        StateNotify(String key) {
            super(false);
            this.key = key;
        }

        @Override
        void handleDraw(GuiGraphics graphics, Font font, float w, float h) {
            drawTextBox(graphics, font, local(key), w / 2 + 10, h / 2 + 10);
        }

        @Override
        void handleClicking(BlockHitResult result) {
        }
    }

    private class StateNotifyAndQuit extends StateNotify {
        StateNotifyAndQuit(String key) {
            super(key);
        }

        @Override
        void handleDraw(GuiGraphics graphics, Font font, float w, float h) {
            super.handleDraw(graphics, font, w, h);
            if (getDeltaTime() > 1000L) dispose();
        }
    }

    private class StateNotifyAndReturn extends StateNotify {
        final State toSwitch;

        StateNotifyAndReturn(String key, State toSwitch) {
            super(key);
            this.toSwitch = toSwitch;
        }

        @Override
        void handleDraw(GuiGraphics graphics, Font font, float w, float h) {
            super.handleDraw(graphics, font, w, h);
            if (getDeltaTime() > 700L) setState(toSwitch);
        }
    }

    private class StateStart extends State {
        boolean started = false;

        StateStart() {
            super(false);
        }

        @Override
        void handleDraw(GuiGraphics graphics, Font font, float w, float h) {
            drawTextBox(graphics, font, local("s0_0"), w / 2 + 10, h / 2 + 10);
        }

        @Override
        void handleClicking(BlockHitResult result) {
            if (result == null) {
                setState(null);
                return;
            }
            if (started) return;
            BlockEntity te = resolveTile(world, result.getBlockPos());
            if (te instanceof IWirelessNode node) {
                setState(new StateAuthorizeNode(node));
            } else if (te instanceof IWirelessMatrix matrix) {
                started = true;
                BlockPos matrixPos = posOf(matrix);
                if (matrixPos == null) {
                    setState(new StateNotifyAndQuit("e0"));
                    return;
                }
                startTransmitting();
                request("query_ssid", matrixPos, matrixPos, "", (ok, ssid) -> {
                    if (current != StateStart.this) return;
                    if (!ok) {
                        setState(new StateNotifyAndQuit("e0"));
                    } else {
                        setState(new StateAuthorize(matrix, ssid));
                    }
                });
            } else {
                setState(new StateNotifyAndQuit("e4"));
            }
        }
    }

    private class StateAuthorize extends State {
        final IWirelessMatrix matrix;
        final String ssid;
        String pass = "";

        StateAuthorize(IWirelessMatrix matrix, String ssid) {
            super(true);
            this.matrix = matrix;
            this.ssid = ssid == null ? "" : ssid;
        }

        @Override
        void handleDraw(GuiGraphics graphics, Font font, float w, float h) {
            graphics.pose().pushPose();
            graphics.pose().translate(w / 2 + 10, h / 2 - 10, 0);
            drawBox(graphics, 0, 0, 140, 40);
            String stars = "*".repeat(pass.length());
            drawText(graphics, font, "SSID: " + ssid, 10, 5, 0xFFBFBFBF);
            drawText(graphics, font, "PASS: " + stars, 10, 15, 0xFFFFFFFF);
            drawText(graphics, font, local("s1_0"), 10, 25, 0xFF30FFFF);
            graphics.pose().popPose();
        }

        @Override
        void handleClicking(BlockHitResult result) {
        }

        @Override
        void handleKeyInput(char ch, int kid) {
            if (isAllowedChar(ch)) {
                pass = pass + ch;
            } else if (kid == GLFW.GLFW_KEY_ENTER || kid == GLFW.GLFW_KEY_KP_ENTER) {
                State state = new StateNotify("s1_1");
                setState(state);
                state.startTransmitting();
                BlockPos pos = posOf(matrix);
                request("auth_matrix", pos, pos, pass, (ok, data) -> {
                    if (current != state) return;
                    if (ok) {
                        setState(new StateDoMatrixLink(matrix, pass));
                    } else {
                        setState(new StateNotifyAndQuit("e1"));
                    }
                });
            } else if (kid == GLFW.GLFW_KEY_BACKSPACE) {
                if (!pass.isEmpty()) pass = pass.substring(0, pass.length() - 1);
            }
        }
    }

    private class StateAuthorizeNode extends State {
        final IWirelessNode node;
        final String name;
        String pass = "";

        StateAuthorizeNode(IWirelessNode node) {
            super(true);
            this.node = node;
            this.name = node.getNodeName();
        }

        @Override
        void handleDraw(GuiGraphics graphics, Font font, float w, float h) {
            graphics.pose().pushPose();
            graphics.pose().translate(w / 2 + 10, h / 2 - 10, 0);
            drawBox(graphics, 0, 0, 140, 40);
            String stars = "*".repeat(pass.length());
            drawText(graphics, font, "NAME: " + name, 10, 5, 0xFFBFBFBF);
            drawText(graphics, font, "PASS: " + stars, 10, 15, 0xFFFFFFFF);
            drawText(graphics, font, local("s1_1"), 10, 25, 0xFF30FFFF);
            graphics.pose().popPose();
        }

        @Override
        void handleClicking(BlockHitResult result) {
        }

        @Override
        void handleKeyInput(char ch, int kid) {
            if (isAllowedChar(ch)) {
                pass = pass + ch;
            } else if (kid == GLFW.GLFW_KEY_ENTER || kid == GLFW.GLFW_KEY_KP_ENTER) {
                State state = new StateNotify("s1_1");
                setState(state);
                state.startTransmitting();
                BlockPos pos = posOf(node);
                request("auth_node", pos, pos, pass, (ok, data) -> {
                    if (current != state) return;
                    if (ok) {
                        setState(new StateDoNodeLink(node, pass));
                    } else {
                        setState(new StateNotifyAndQuit("e1"));
                    }
                });
            } else if (kid == GLFW.GLFW_KEY_BACKSPACE) {
                if (!pass.isEmpty()) pass = pass.substring(0, pass.length() - 1);
            }
        }
    }

    private class StateDoMatrixLink extends State {
        final IWirelessMatrix matrix;
        final String pass;

        StateDoMatrixLink(IWirelessMatrix matrix, String pass) {
            super(false);
            this.matrix = matrix;
            this.pass = pass;
        }

        @Override
        void handleDraw(GuiGraphics graphics, Font font, float w, float h) {
            drawTextBox(graphics, font, local("s2_0"), w / 2 + 10, h / 2 + 10);
        }

        @Override
        void handleClicking(BlockHitResult result) {
            BlockEntity te = result == null ? null : resolveTile(world, result.getBlockPos());
            if (!(te instanceof IWirelessNode node)) {
                setState(new StateNotifyAndQuit("e4"));
                return;
            }
            State state = new StateNotify("e5");
            setState(state);
            state.startTransmitting();
            request("link_node", posOf(node), posOf(matrix), pass, (ok, data) -> {
                if (current != state) return;
                if (ok) {
                    setState(new StateNotifyAndReturn("e6", StateDoMatrixLink.this));
                } else {
                    setState(new StateNotifyAndQuit("e2"));
                }
            });
        }
    }

    private class StateDoNodeLink extends State {
        final IWirelessNode node;
        final String pass;

        StateDoNodeLink(IWirelessNode node, String pass) {
            super(false);
            this.node = node;
            this.pass = pass;
        }

        @Override
        void handleDraw(GuiGraphics graphics, Font font, float w, float h) {
            drawTextBox(graphics, font, local("s3_0"), w / 2 + 10, h / 2 + 10);
        }

        @Override
        void handleClicking(BlockHitResult result) {
            if (result == null) {
                setState(new StateNotifyAndQuit("e4"));
                return;
            }
            BlockEntity te = resolveTile(world, result.getBlockPos());
            if (!(te instanceof IWirelessUser user)) {
                setState(new StateNotifyAndQuit("e4"));
                return;
            }
            State state = new StateNotify("e5");
            setState(state);
            state.startTransmitting();
            request("link_user", posOf(user), posOf(node), pass, (ok, data) -> {
                if (current != state) return;
                if (ok) {
                    setState(new StateNotifyAndReturn("e6", StateDoNodeLink.this));
                } else {
                    setState(new StateNotifyAndQuit("e3"));
                }
            });
        }
    }

    // ==================== Password keyboard screen ====================

    private static class FreqInputScreen extends CGuiScreen {
        private final FreqTransmitterGui host;

        FreqInputScreen(FreqTransmitterGui host) {
            super(Component.empty());
            this.host = host;
        }

        @Override
        protected void initGui() {
            // Transparent keyboard capture layer; HUD is drawn directly by the overlay.
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            host.drawHud(graphics, this.width, this.height);
        }

        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                host.returnToTerminal();
                return true;
            }
            if (host.current == null) return true;
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                host.current.handleKeyInput('\0', GLFW.GLFW_KEY_ENTER);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                host.current.handleKeyInput('\0', GLFW.GLFW_KEY_BACKSPACE);
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }

        @Override
        public boolean charTyped(char chr, int modifiers) {
            if (host.current != null && isAllowedChar(chr)) {
                host.current.handleKeyInput(chr, 0);
                return true;
            }
            return super.charTyped(chr, modifiers);
        }

        @Override
        public void removed() {
            super.removed();
            if (host.inputScreen == this) {
                host.inputScreen = null;
                if (!host.disposed) host.visible = true;
            }
        }
    }
}
