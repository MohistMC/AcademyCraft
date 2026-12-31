package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.DrawTexture;
import cn.lambdalib2.cgui.component.TextBox;
import com.mohistmc.academy.client.sound.ClientSoundUtils;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.terminal.AppRegistry;
import com.mohistmc.academy.terminal.TerminalApp;
import com.mohistmc.academy.world.AcademySounds;
import com.mohistmc.academy.world.block.DevMachineType;
import com.mohistmc.academy.world.item.DeveloperPortable;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector4f;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

/** Data Terminal reproducing 1.12.2 TerminalUI (terminal.xml, 3D perspective panel, virtual cursor). */
@OnlyIn(Dist.CLIENT)
public class DataTerminalGui extends AcademyCGuiScreen {

    /** 1.12.2 TerminalUI constants. */
    public static final int MAX_MX = 605, MAX_MY = 740;
    public static final float SENSITIVITY = 0.7f;
    public static final double BALANCE_SPEED = 3000;
    private static final float START_X = 65, START_Y = 155, STEP_X = 180, STEP_Y = 180;
    private static final float FOV = 50f, NEAR = 1f, FAR = 100f;

    private static boolean routesBound = false;
    private int installedAppCount;
    private long createTime;
    private final Map<String, Integer> cardOrder = new HashMap<>();
    private final Map<Widget, TerminalApp> appByWidget = new IdentityHashMap<>();
    private final List<Widget> apps = new ArrayList<>();
    private final Map<String, Boolean> lastSelected = new HashMap<>();
    private Widget cursorWidget;
    private DrawTexture arrowUp;
    private DrawTexture arrowDown;

    private float mouseX = 150, mouseY = 150;
    private float buffX = 150, buffY = 150;
    private double pendingDX, pendingDY;
    private double lastFrameTime;
    private boolean cursorGrabbed;
    private int scroll;
    private int selection;

    private static final ResourceLocation APP_BACK = ResourceLocation.fromNamespaceAndPath(
            "academy", "textures/guis/data_terminal/app_back.png");
    private static final ResourceLocation APP_BACK_HIGHLIGHT = ResourceLocation.fromNamespaceAndPath(
            "academy", "textures/guis/data_terminal/app_back_highlight.png");
    private static final ResourceLocation CURSOR = ResourceLocation.fromNamespaceAndPath(
            "academy", "textures/guis/data_terminal/cursor.png");

    public DataTerminalGui() {
        super(Component.translatable("gui.academy.data_terminal"));
        this.floating3D = true;
        this.rightSideAnchor = true;
    }

    @Override
    protected void init() {
        super.init();
        grabCursor();
    }

    @Override
    public void removed() {
        releaseCursor();
        super.removed();
    }

    private void grabCursor() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.mouseHandler != null) {
            long window = mc.getWindow().getWindow();
            InputConstants.grabOrReleaseMouse(window, GLFW.GLFW_CURSOR_DISABLED,
                    mc.getWindow().getScreenWidth() / 2.0, mc.getWindow().getScreenHeight() / 2.0);
            mc.mouseHandler.setIgnoreFirstMove();
            cursorGrabbed = true;
            pendingDX = pendingDY = 0;
        }
    }

    private void releaseCursor() {
        if (!cursorGrabbed) return;
        cursorGrabbed = false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getWindow() != null) {
            long window = mc.getWindow().getWindow();
            InputConstants.grabOrReleaseMouse(window, GLFW.GLFW_CURSOR_NORMAL,
                    mc.getWindow().getScreenWidth() / 2.0, mc.getWindow().getScreenHeight() / 2.0);
        }
    }

    private static void useLinearFilter(ResourceLocation texture) {
        if (texture == null) return;
        AbstractTexture tex = Minecraft.getInstance().getTextureManager().getTexture(texture);
        if (tex != null) tex.setFilter(true, false);
    }

    @Override
    protected void initGui() {
        bindBuiltinRoutes();
        loadGui("guis/terminal.xml");
        // The panel sways continuously in perspective; nearest filtering makes the dark right-edge
        // stripe and translucent panel borders pop between texels, reading as a flickering shadow.
        useLinearFilter(ResourceLocation.fromNamespaceAndPath("academy", "textures/guis/data_terminal/back.png"));
        useLinearFilter(APP_BACK);
        useLinearFilter(APP_BACK_HIGHLIGHT);
        useLinearFilter(CURSOR);
        useLinearFilter(ResourceLocation.fromNamespaceAndPath("academy", "textures/guis/data_terminal/logo.png"));
        useLinearFilter(ResourceLocation.fromNamespaceAndPath("academy", "textures/guis/data_terminal/arrow_up.png"));
        useLinearFilter(ResourceLocation.fromNamespaceAndPath("academy", "textures/guis/data_terminal/arrow_down.png"));
        Widget back = widget("back");
        Widget template = widget("back/app_template");
        if (back == null || template == null) return;
        template.transform().doesDraw = false;

        Minecraft mc = Minecraft.getInstance();
        PlayerAbilityData data = mc.player == null ? null
                : mc.player.getData(AcademyAttachments.PLAYER_ABILITY);
        setText("back/text_static_0", "DATA");
        setText("back/text_static_1", "TERMINAL");
        if (data != null) {
            setText("back/text_username", mc.player.getName().getString());
        }
        Widget loading = widget("back/icon_loading");
        if (loading != null) loading.transform().doesDraw = false;
        Widget loadingText = widget("back/text_loading");
        if (loadingText != null) loadingText.transform().doesDraw = false;

        Widget up = widget("back/arrow_up");
        arrowUp = up == null ? null : up.getComponent(DrawTexture.class);
        Widget down = widget("back/arrow_down");
        arrowDown = down == null ? null : down.getComponent(DrawTexture.class);

        cardOrder.clear();
        appByWidget.clear();
        apps.clear();
        lastSelected.clear();
        List<TerminalApp> allApps = AppRegistry.getAllApps();
        int index = 0;
        for (TerminalApp app : allApps) {
            if (data != null && !data.hasApp(app.getAppId())) continue;
            int order = index++;
            Widget card = template.copy();
            card.name = "app_" + app.getAppId();
            card.transform().doesDraw = false;
            DrawTexture drawer = card.getComponent(DrawTexture.class);
            if (drawer != null) drawer.setTexture(APP_BACK);
            Widget icon = card.child("icon");
            if (icon != null) {
                DrawTexture dt = icon.getComponent(DrawTexture.class);
                if (dt != null) {
                    dt.setTexture(app.getIcon());
                    useLinearFilter(app.getIcon());
                }
            }
            Widget text = card.child("text");
            if (text != null) {
                TextBox box = text.getComponent(TextBox.class);
                if (box != null) box.setContent(Component.translatable(app.getNameKey()).getString());
            }
            cardOrder.put(card.name, order);
            appByWidget.put(card, app);
            apps.add(card);
            back.addWidget(card);
            lastSelected.put(card.name, true);
        }
        installedAppCount = apps.size();

        cursorWidget = new Widget("terminal_cursor");
        cursorWidget.transform().doesDraw = true;
        cursorWidget.transform().doesListenKey = false;
        cursorWidget.transform().width = 20;
        cursorWidget.transform().height = 20;
        DrawTexture cursorTex = new DrawTexture(cursorWidget);
        cursorTex.setTexture(CURSOR);
        cursorTex.setColor(0x66FFFFFF);
        cursorWidget.addComponent(cursorTex);
        back.addWidget(cursorWidget);

        createTime = System.currentTimeMillis();
        lastFrameTime = 0;
        scroll = 0;
        updatePositions();
    }

    @Override
    public void render(GuiGraphics graphics, int realMouseX, int realMouseY, float partialTick) {
        updateVirtualMouse();

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        setText("back/text_username", mc.player.getName().getString());
        long dayTime = mc.level == null ? 0 : mc.level.getDayTime() % 24000;
        int hour = (int) (dayTime / 1000);
        int minutes = (int) ((dayTime % 1000) * 60 / 1000);
        String timeText = String.format("%02d:%02d", hour, minutes);
        setText("back/text_appcount", Component.translatable("gui.academy.terminal.appcount",
                installedAppCount).getString() + ", " + timeText);

        float aspect = (float) this.width / Math.max(1, this.height);
        // Vertices are CPU-transformed with perspective divide, so the perspective projection must be
        // applied on the GPU side (RenderSystem projection/model-view), not through the pose matrix.
        Matrix4f projection = terminalProjection(aspect);
        Matrix4f view = terminalViewModel(aspect, buffX, buffY, System.currentTimeMillis());
        graphics.flush();
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(projection, VertexSorting.ORTHOGRAPHIC_Z);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(false);
        Matrix4fStack stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.set(view);
        RenderSystem.applyModelViewMatrix();
        graphics.pose().pushPose();
        gui.render(graphics, (int) mouseX, (int) mouseY, partialTick, 0, 0, 0, 0);
        graphics.flush();
        graphics.pose().popPose();
        RenderSystem.depthMask(true);
        stack.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
    }

    private void updateVirtualMouse() {
        double now = System.currentTimeMillis();
        if (lastFrameTime == 0) lastFrameTime = now;
        double dt = (now - lastFrameTime) / 1000.0;
        lastFrameTime = now;

        // 1.12.2 TerminalUI.draw: edge scrolling uses the clamped pointer from the previous frame.
        if (mouseY == 0) {
            if (scroll > 0) scroll--;
        }
        if (mouseY == MAX_MY) {
            if (scroll < getMaxScroll()) scroll++;
        }

        mouseX += (float) pendingDX;
        mouseY += (float) pendingDY;
        pendingDX = pendingDY = 0;
        mouseX = Math.max(0, Math.min(MAX_MX, mouseX));
        mouseY = Math.max(0, Math.min(MAX_MY, mouseY));

        buffX = balance(dt, buffX, mouseX);
        buffY = balance(dt, buffY, mouseY);

        selection = selectionIndex(mouseX, mouseY);
        int max = getMaxScroll();
        if (scroll > max) scroll = max;
        updatePositions();
        updateAppVisuals();

        if (cursorWidget != null) {
            boolean anySelected = selectedAppIndex() >= 0;
            double csize = (anySelected ? 1.3 : 1.0)
                    * (20 + Math.sin(System.currentTimeMillis() / 300.0) * 2);
            cursorWidget.transform().width = csize;
            cursorWidget.transform().height = csize;
            cursorWidget.transform().x = buffX - csize / 2.0;
            cursorWidget.transform().y = buffY - csize / 2.0 + 120.0;
        }
    }

    private static float balance(double dt, float from, float to) {
        double d = to - from;
        return (float) (from + Math.min(BALANCE_SPEED * dt, Math.abs(d)) * Math.signum(d));
    }

    private int getMaxScroll() {
        int rows = apps.size() % 3 == 0 ? apps.size() / 3 : apps.size() / 3 + 1;
        return Math.max(0, rows - 3);
    }

    private int selectedAppIndex() {
        int lookup = scroll + selection;
        return lookup < apps.size() ? lookup : -1;
    }

    private Widget selectedAppWidget() {
        int index = selectedAppIndex();
        return index < 0 ? null : apps.get(index);
    }

    private void updatePositions() {
        int max = getMaxScroll();
        if (scroll > max) scroll = max;
        for (int i = 0; i < apps.size(); i++) {
            Widget card = apps.get(i);
            int order = i - scroll * 3;
            boolean visible = order >= 0 && order < 9;
            card.transform().doesDraw = visible;
            if (visible) {
                card.transform().x = START_X + STEP_X * (order % 3);
                card.transform().y = START_Y + STEP_Y * (order / 3);
            }
        }
        if (arrowUp != null) arrowUp.enabled = scroll > 0;
        if (arrowDown != null) arrowDown.enabled = scroll < max;
    }

    private void updateAppVisuals() {
        double lifetime = (System.currentTimeMillis() - createTime) / 1000.0;
        Widget selected = selectedAppWidget();
        for (Widget card : apps) {
            boolean isSelected = card == selected;
            int order = cardOrder.getOrDefault(card.name, 0);
            // 1.12.2 TerminalUI.AppHandler: staggered 0.1s delay + 0.4s fade-in.
            float mAlpha = (float) Math.clamp((lifetime - (order + 1) * 0.1) / 0.40, 0, 1);
            DrawTexture drawer = card.getComponent(DrawTexture.class);
            if (drawer != null) {
                drawer.setTexture(isSelected ? APP_BACK_HIGHLIGHT : APP_BACK);
                drawer.color = (drawer.color & 0x00FFFFFF) | ((int) (255 * mAlpha) << 24);
                drawer.zLevel = isSelected ? 40 : 10;
            }
            Widget iconW = card.child("icon");
            DrawTexture icon = iconW == null ? null : iconW.getComponent(DrawTexture.class);
            if (icon != null) {
                icon.color = (icon.color & 0x00FFFFFF)
                        | ((int) (255 * mAlpha * (isSelected ? 0.8 : 0.6)) << 24);
                icon.zLevel = isSelected ? 40 : 10;
            }
            Widget textW = card.child("text");
            TextBox text = textW == null ? null : textW.getComponent(TextBox.class);
            if (text != null) {
                text.color = (text.color & 0x00FFFFFF)
                        | ((int) (255 * (0.10 + (isSelected ? 0.72 : 0.10) * mAlpha)) << 24);
                text.zLevel = isSelected ? 40 : 10;
            }
            boolean wasSelected = lastSelected.getOrDefault(card.name, true);
            lastSelected.put(card.name, isSelected);
            if (isSelected && !wasSelected) {
                ClientSoundUtils.playClient(AcademySounds.TERMINAL_SELECT, SoundSource.MASTER, 0.2f, 1.0f);
            }
        }
    }

    /** 1.12.2 selection grid: 3x3 over the 605x740 virtual pointer area. */
    public static int selectionIndex(float mouseX, float mouseY) {
        int row = (int) ((mouseY - 0.01f) / MAX_MY * 3);
        int col = (int) ((mouseX - 0.01f) / MAX_MX * 3);
        row = Math.max(0, Math.min(2, row));
        col = Math.max(0, Math.min(2, col));
        return row * 3 + col;
    }

    /**
     * Perspective projection for the GPU pipeline with the depth row flattened to NDC z = -0.98.
     * MC GUI render types use LEQUAL depth test + depth write; real perspective depth makes the
     * overlapping terminal layers z-fight. NDC z = -1 (window depth 0) sits on the clip boundary and
     * can be dropped by rounding, making layers blink, so keep a small margin inside the frustum:
     * still in front of every regular GUI element (depth 0.05) while every terminal layer shares the
     * same depth and passes LEQUAL in painter order.
     */
    public static Matrix4f terminalProjection(float aspect) {
        Matrix4f projection = new Matrix4f().perspective((float) Math.toRadians(FOV), aspect, NEAR, FAR);
        Vector4f wRow = projection.getRow(3, new Vector4f());
        projection.setRow(2, wRow.mul(-0.98f));
        return projection;
    }

    /**
     * 1.12.2 TerminalUI.draw projection: gluPerspective(50, aspect, 1, 100) with the
     * translate/rotate/scale chain including pointer-driven yaw/pitch.
     */
    public static Matrix4f terminalViewProjection(float aspect, float buffX, float buffY, double timeMs) {
        Matrix4f projection = new Matrix4f().perspective((float) Math.toRadians(FOV), aspect, NEAR, FAR);
        return projection.mul(terminalViewModel(aspect, buffX, buffY, timeMs));
    }

    /** 1.12.2 TerminalUI GL_MODELVIEW chain (viewport tilt + pointer-driven yaw/pitch + scale). */
    public static Matrix4f terminalViewModel(float aspect, float buffX, float buffY, double timeMs) {
        float yaw = (float) (-18 - 4 * (buffX / MAX_MX - 0.5) + Math.sin(timeMs / 1000.0));
        float pitch = (float) (7 + 4 * (buffY / MAX_MY - 0.5));
        return new Matrix4f()
                .translate(0.35f * aspect, 1.2f, -4f)
                .translate(1f, -1.8f, 0f)
                .rotateZ((float) Math.toRadians(-1.6))
                .rotateY((float) Math.toRadians(yaw))
                .rotateX((float) Math.toRadians(pitch))
                .translate(-1f, 1.8f, 0f)
                .scale(1f / 310f, -1f / 310f, 1f / 310f);
    }

    @Override
    public void mouseMoved(double mx, double my) {
        if (!cursorGrabbed) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.mouseHandler == null) return;
        pendingDX += mc.mouseHandler.getXVelocity() * SENSITIVITY;
        pendingDY += mc.mouseHandler.getYVelocity() * SENSITIVITY;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            Widget selected = selectedAppWidget();
            TerminalApp app = selected == null ? null : appByWidget.get(selected);
            if (app != null) {
                ClientSoundUtils.playClient(AcademySounds.TERMINAL_CONFIRM, SoundSource.MASTER, 0.5f, 1.0f);
                app.open(Minecraft.getInstance());
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return true;
    }

    private static void bindBuiltinRoutes() {
        if (routesBound) return;
        routesBound = true;
        AppRegistry.bindOpenAction(AppRegistry.SKILL_TREE, mc -> {
            int energy = 0;
            if (mc.player != null && mc.player.getMainHandItem().getItem() instanceof DeveloperPortable portable) {
                energy = portable.getEnergyStored(mc.player.getMainHandItem());
            }
            mc.setScreen(new SkillTreeGui(true, false, DevMachineType.PORTABLE,
                    energy, DeveloperPortable.MAX_ENERGY, null).returnToTerminalOnEsc());
        });
        AppRegistry.bindOpenAction(AppRegistry.SETTINGS, mc -> mc.setScreen(new SettingsAppGui().returnToTerminalOnEsc()));
        AppRegistry.bindOpenAction(AppRegistry.TUTORIAL, mc -> mc.setScreen(new TutorialAppGui(true).returnToTerminalOnEsc()));
        AppRegistry.bindOpenAction(AppRegistry.MEDIA_PLAYER, mc -> mc.setScreen(new MediaPlayerAppGui().returnToTerminalOnEsc()));
        AppRegistry.bindOpenAction(AppRegistry.FREQ_TRANSMITTER, FreqTransmitterGui::open);
        AppRegistry.bindOpenAction(AppRegistry.ABOUT, mc -> mc.setScreen(new AboutAppGui().returnToTerminalOnEsc()));
        AppRegistry.bindOpenAction(AppRegistry.KNOWLEDGE_RECORD, mc -> mc.setScreen(new LifeRecordGui().returnToTerminalOnEsc()));
    }
}
