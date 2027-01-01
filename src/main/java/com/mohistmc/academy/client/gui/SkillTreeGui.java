package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.CGUIComponent;
import cn.lambdalib2.cgui.component.DrawTexture;
import cn.lambdalib2.cgui.component.ProgressBar;
import cn.lambdalib2.cgui.component.TextBox;
import cn.lambdalib2.cgui.component.Transform;
import cn.lambdalib2.util.GameTimer;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.network.RequestNodesPacket;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.Skill;
import com.mohistmc.academy.skill.SkillRegistry;
import com.mohistmc.academy.skill.develop.DevelopProgress;
import com.mohistmc.academy.world.AcademyItems;
import com.mohistmc.academy.network.DevelopCommandPacket;
import com.mohistmc.academy.world.block.DevMachineType;
import com.mohistmc.academy.world.item.DeveloperPortable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 1.12.2 DeveloperUI (SkillTree.scala / rework/page_developer.xml):
 * left ability+machine panel with Power/Sync Rate bars, right circuit background
 * with 23x23 circular skill nodes, 31x31 radial proficiency rings and tapered lines.
 */
@OnlyIn(Dist.CLIENT)
public class SkillTreeGui extends AcademyCGuiScreen {

    private static final ResourceLocation TEX_AREA_BACK = tex("guis/effect/effect_developer_background");
    private static final ResourceLocation TEX_SKILL_BACK = tex("guis/developer/skill_back");
    private static final ResourceLocation TEX_SKILL_OUTLINE = tex("guis/developer/skill_outline");
    private static final ResourceLocation TEX_LINE = tex("guis/developer/line");
    private static final ResourceLocation TEX_NO_CATEGORY = tex("guis/icons/icon_nocategory");

    /** 1.12.2 Common: WidgetSize=16, TotalSize=23, ProgSize=31, IconSize=14. */
    private static final double WIDGET_SIZE = 16.0;
    private static final double TOTAL_SIZE = 23.0;
    private static final double PROG_SIZE = 31.0;
    private static final double ICON_SIZE = 14.0;
    private static final double DRAW_ALIGN = (WIDGET_SIZE - TOTAL_SIZE) / 2;
    private static final double PROG_ALIGN = (TOTAL_SIZE - PROG_SIZE) / 2;
    private static final double ICON_ALIGN = (TOTAL_SIZE - ICON_SIZE) / 2;
    private static final double LINE_END_OFFSET = 12.2;
    /** 1.12.2 Common.initialize: back_scale=1.01, max_du=0.01, max_du_skills=10. */
    private static final double BACK_SCALE = 1.01;
    private static final double BACK_SCALE_INV = 1.0 / BACK_SCALE;
    private static final double MAX_DU = BACK_SCALE - 1.0;
    private static final double PARALLAX_SKILLS = 10.0;
    private static final double HOVER_TRANSIT_TIME = 0.1;
    private static final double BACK_TEX_W = 512.0;
    private static final double BACK_TEX_H = 279.0;

    private final boolean readOnly;
    private final DevMachineType devType;
    private final int energy, maxEnergy;
    private final BlockPos devPos;
    private Skill hoveredSkill;
    private double parallaxX, parallaxY;
    private final Map<String, HoverState> hoverStates = new HashMap<>();
    private DevConsole console;
    private DevOverlay overlay;
    private DevWirelessOverlay wirelessOverlay;
    private boolean rendering;
    private boolean pendingRebuild;

    public SkillTreeGui() { this(false, false, null, 0, 0, null); }
    public SkillTreeGui(boolean fromTerminal) { this(fromTerminal, false, null, 0, 0, null); }
    public SkillTreeGui(boolean fromTerminal, boolean readOnly) { this(fromTerminal, readOnly, null, 0, 0, null); }
    public SkillTreeGui(boolean fromTerminal, boolean readOnly, DevMachineType devType, int energy, int maxEnergy) {
        this(fromTerminal, readOnly, devType, energy, maxEnergy, null);
    }
    public SkillTreeGui(boolean fromTerminal, boolean readOnly, DevMachineType devType,
                        int energy, int maxEnergy, BlockPos devPos) {
        super(Component.translatable("gui.academy.tree.title"));
        this.readOnly = readOnly;
        this.devType = devType;
        this.energy = energy;
        this.maxEnergy = maxEnergy;
        this.devPos = devPos;
    }

    /** 1.21.1 blit requires the full resource path: textures/<path>.png. */
    private static ResourceLocation tex(String path) {
        String p = path.startsWith("textures/") ? path : "textures/" + path;
        if (!p.endsWith(".png")) p += ".png";
        return ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, p);
    }


    @Override
    public void onClose() {
        if (devPos != null && devType != DevMachineType.PORTABLE) {
            PacketDistributor.sendToServer(new DevelopCommandPacket("unuse", devType.ordinal(), Optional.of(devPos)));
        }
        super.onClose();
    }

    @Override
    protected void initGui() {
        loadGui("guis/rework/page_developer.xml");
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        PlayerAbilityData data = mc.player.getData(AcademyAttachments.PLAYER_ABILITY);

        String categoryId = data.hasAbility() ? data.getCurrentAbility().id() : null;
        DrawTexture icon = component("main/parent_left/panel_ability/logo_ability", DrawTexture.class);
        if (icon != null) icon.setTexture(categoryId == null ? TEX_NO_CATEGORY : developerIcon(categoryId));
        setText("main/parent_left/panel_ability/text_abilityname", data.hasAbility()
                ? Component.translatable(data.getCurrentAbility().getTranslationKey()).getString()
                : "N/A");
        // Keep EXP and level description on one line without overlapping (1.12.2 panel_ability).
        TextBox expBox = component("main/parent_left/panel_ability/text_exp", TextBox.class);
        if (expBox != null) expBox.fontSize = 7;
        Widget levelWidget = widget("main/parent_left/panel_ability/text_level");
        if (levelWidget != null) {
            levelWidget.transform().alignWidth = Transform.Align.RIGHT;
            levelWidget.transform().x = 0;
            levelWidget.transform().width = 52;
            TextBox levelBox = levelWidget.getComponent(TextBox.class);
            if (levelBox != null) levelBox.fontSize = 7;
        }

        // Only TileDeveloper exposes the "Current Node" wireless button; portable has none.
        boolean isTile = devPos != null && devType != DevMachineType.PORTABLE;
        setVisible("main/parent_left/panel_machine/text_wireless", isTile);
        setVisible("main/parent_left/panel_machine/button_wireless", isTile);
        // 1.12.2 page_developer.xml ships hardcoded English labels; localize them at runtime.
        setLocalized("main/parent_left/panel_machine/text_wireless", "gui.academy.dev.current_node");
        setLocalized("main/parent_left/panel_machine/text_power", "gui.academy.dev.power");
        setLocalized("main/parent_left/panel_machine/text_syncrate", "gui.academy.dev.sync_rate");
        if (isTile) {
            bind("main/parent_left/panel_machine/button_wireless", () ->
                    wirelessOverlay = new DevWirelessOverlay(devPos, this::rebuildGui));
            setText("main/parent_left/panel_machine/button_wireless/text_nodename", connectedNodeName());
            AcademyCGuiContainerScreen.clearNodeCache();
            PacketDistributor.sendToServer(new RequestNodesPacket(devPos));
        }

        Widget upgrade = widget("main/parent_left/panel_ability/btn_upgrade");
        List<Skill> allSkills = data.hasAbility()
                ? SkillRegistry.getSkillsByCategory(data.getCurrentAbility()) : List.of();
        boolean canUpgrade = !readOnly && devType != null && isTile
                && data.hasAbility() && data.getPlayerLevel() < 5
                && levelProgress(data, allSkills) >= 1.0f;
        if (upgrade != null) {
            upgrade.transform().doesDraw = canUpgrade;
            if (canUpgrade) upgrade.listenClick(() -> overlay = new DevOverlay(
                    DevOverlay.Kind.LEVEL_UP, null, devType, devPos, readOnly, uiScale));
        }
        setVisible("main/parent_left/panel_ability/text_level", !canUpgrade);

        boolean holdingCoil = mc.player.getMainHandItem().is(AcademyItems.MAGNETIC_COIL.get());
        Optional<BlockPos> pos = devPos == null ? Optional.empty() : Optional.of(devPos);
        if (devType != null && !data.hasAbility()) {
            console = new DevConsole(false, true, mc.player.getName().getString(),
                    devType.ordinal(), pos, () -> DevConsole.currentProgress(mc.player), this::rebuildGui);
        } else if (devType != null && holdingCoil) {
            console = new DevConsole(true, true, mc.player.getName().getString(),
                    devType.ordinal(), pos, () -> DevConsole.currentProgress(mc.player), this::rebuildGui);
        } else {
            console = null;
        }

        Widget area = widget("main/parent_right/area");
        if (area != null) area.clearWidgets();
        // 1.12.2 SkillTree.scala Common.initialize never binds main to a back action;
        // doing so makes every panel click bubble up and reopen the terminal.
        refreshLiveStatus();
    }

    private void rebuildGui() {
        // DevConsole.tick() can request a rebuild from inside render(); clearing the
        // widget tree and console mid-frame would leave render() with a stale/null console.
        if (rendering) {
            pendingRebuild = true;
            return;
        }
        gui.clear();
        overlay = null;
        wirelessOverlay = null;
        initGui();
        computeOrigin();
    }

    private static ResourceLocation developerIcon(String categoryId) {
        ResourceLocation direct = tex("guis/icons/icon_" + categoryId);
        if (Minecraft.getInstance().getResourceManager().getResource(direct).isPresent()) return direct;
        return tex("abilities/" + categoryId + "/icon.png");
    }

    private <T extends CGUIComponent> T component(String path, Class<T> cls) {
        Widget w = widget(path);
        return w == null ? null : w.getComponent(cls);
    }

    private void setVisible(String path, boolean visible) {
        Widget w = widget(path);
        if (w != null) w.transform().doesDraw = visible;
    }

    private static String connectedNodeName() {
        int idx = AcademyCGuiContainerScreen.getConnectedIndex();
        List<AcademyCGuiContainerScreen.NodeEntry> nodes = AcademyCGuiContainerScreen.getCachedNodes();
        return idx >= 0 && idx < nodes.size() ? nodes.get(idx).name() : "N/A";
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        rendering = true;
        try {
            renderInner(graphics, mouseX, mouseY, partialTick);
        } finally {
            rendering = false;
        }
        if (pendingRebuild) {
            pendingRebuild = false;
            rebuildGui();
        }
    }

    private void renderInner(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (wirelessOverlay != null) {
            wirelessOverlay.render(graphics, mouseX, mouseY, partialTick, uiScale);
            return;
        }
        refreshLiveStatus();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        PlayerAbilityData data = mc.player.getData(AcademyAttachments.PLAYER_ABILITY);
        Widget area = widget("main/parent_right/area");
        if (area == null) return;

        double s = uiScale;
        double ax = originX + area.absX * s;
        double ay = originY + area.absY * s;
        double aw = area.transform().effectiveWidth() * s;
        double ah = area.transform().effectiveHeight() * s;
        // 1.12.2 Common.initialize FrameEvent: dx/dy are taken directly from the mouse
        // every frame with no damping, so background and node parallax share one source.
        parallaxX = Math.clamp(mouseX / (double) Math.max(1, this.width), 0, 1) - 0.5;
        parallaxY = Math.clamp(mouseY / (double) Math.max(1, this.height), 0, 1) - 0.5;

        DevConsole activeConsole = console;
        if (activeConsole != null) {
            graphics.fill((int) ax, (int) ay, (int) (ax + aw), (int) (ay + ah), 0x55000000);
            double now = System.currentTimeMillis() / 1000.0;
            activeConsole.tick(now);
            // Guard against any synchronous rebuild triggered by tick().
            if (this.console != activeConsole) return;
            activeConsole.draw(graphics, this.font, (int) (ax + 5 * s), (int) (ay + 5 * s), now);
            if (overlay != null) overlay.render(graphics, this.font, this.width, this.height);
            return;
        }
        if (!data.hasAbility()) {
            String hint = Component.translatable("gui.academy.tree.no_ability").getString();
            graphics.drawString(this.font, hint, (int) (ax + 18 * s), (int) (ay + 62 * s), 0xFFCCCCCC, false);
            if (overlay != null) overlay.render(graphics, this.font, this.width, this.height);
            return;
        }

        drawAreaBackground(graphics, ax, ay, aw, ah);
        List<Skill> skills = potentialSkills(data);
        hoveredSkill = null;
        for (Skill skill : skills) {
            double x = ax + (skill.getGuiX() - parallaxX * PARALLAX_SKILLS) * s;
            double y = ay + (skill.getGuiY() - parallaxY * PARALLAX_SKILLS) * s;
            if (mouseX >= x && mouseX < x + WIDGET_SIZE * s
                    && mouseY >= y && mouseY < y + WIDGET_SIZE * s) {
                hoveredSkill = skill;
            }
        }

        drawLines(graphics, skills, data, ax, ay, s);
        for (Skill skill : skills) {
            drawNode(graphics, skill, data, ax, ay, s, skill == hoveredSkill);
        }
        if (overlay != null) overlay.render(graphics, this.font, this.width, this.height);
    }

    /** 1.12.2 LearningHelper.canBePotentiallyLearned: only skills for the current level or reachable. */
    private static List<Skill> potentialSkills(PlayerAbilityData data) {
        List<Skill> all = SkillRegistry.getSkillsByCategory(data.getCurrentAbility());
        List<Skill> out = new ArrayList<>();
        for (Skill skill : all) {
            if (data.getPlayerLevel() >= skill.getLevel() || data.hasLearnedSkill(skill.getId())
                    || isRootSkill(skill)) {
                out.add(skill);
                continue;
            }
            for (Skill.Prerequisite prereq : skill.getPrerequisites()) {
                if (!prereq.skillId().startsWith("any_level_") && data.hasLearnedSkill(prereq.skillId())) {
                    out.add(skill);
                    break;
                }
            }
        }
        return out;
    }

    /** 1.12.2 Skill.getParent() == null: root skills (including generic brain courses) always show. */
    private static boolean isRootSkill(Skill skill) {
        for (Skill.Prerequisite prereq : skill.getPrerequisites()) {
            if (!prereq.skillId().startsWith("any_level_")) return false;
        }
        return true;
    }

    /** 1.12.2 Common.initialize: scale(x) = (x - 0.5) / back_scale + 0.5. */
    private static double backgroundScale(double x) {
        return (x - 0.5) * BACK_SCALE_INV + 0.5;
    }

    /** 1.12.2 HudUtils.rawRect UV offset, in texture texels (no rounding or clamping). */
    static double backgroundU(double parallax) {
        return backgroundScale(parallax * MAX_DU) * BACK_TEX_W;
    }

    static double backgroundV(double parallax) {
        return backgroundScale(parallax * MAX_DU) * BACK_TEX_H;
    }

    private void drawAreaBackground(GuiGraphics graphics, double ax, double ay, double aw, double ah) {
        int x = (int) Math.round(ax);
        int y = (int) Math.round(ay);
        int w = (int) Math.round(aw);
        int h = (int) Math.round(ah);
        // 1.12.2 draws the circuit background with rawRect(0, 0,
        // scale(dx*max_du), scale(dy*max_du), w, h, back_scale_inv, back_scale_inv).
        // Keep sub-texel precision so the board glides smoothly with the mouse instead
        // of snapping/clamping at integer texels while the skill nodes keep moving.
        int uSize = (int) Math.floor(BACK_SCALE_INV * BACK_TEX_W);
        int vSize = (int) Math.floor(BACK_SCALE_INV * BACK_TEX_H);
        enableAlphaBlend();
        graphics.blit(TEX_AREA_BACK, x, y, w, h,
                (float) backgroundU(parallaxX), (float) backgroundV(parallaxY),
                uSize, vSize, 512, 279);
    }

    /** 1.12.2 CGUI enables GL_BLEND with SRC_ALPHA/ONE_MINUS_SRC_ALPHA for alpha textures. */
    private static void enableAlphaBlend() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private static float nodeAlpha(Skill skill, PlayerAbilityData data) {
        if (data.hasLearnedSkill(skill.getId())) return 1.0f;
        if (isRootSkill(skill)) return 0.7f;
        for (Skill.Prerequisite prereq : skill.getPrerequisites()) {
            if (data.hasLearnedSkill(prereq.skillId())) return 0.7f;
        }
        return 0.25f;
    }

    private void drawLines(GuiGraphics graphics, List<Skill> skills, PlayerAbilityData data,
                           double ax, double ay, double s) {
        for (Skill skill : skills) {
            float alpha = nodeAlpha(skill, data) * (data.hasLearnedSkill(skill.getId()) ? 1.0f : 0.4f);
            double cx = ax + (skill.getGuiX() - parallaxX * PARALLAX_SKILLS + WIDGET_SIZE / 2) * s;
            double cy = ay + (skill.getGuiY() - parallaxY * PARALLAX_SKILLS + WIDGET_SIZE / 2) * s;
            for (Skill.Prerequisite prereq : skill.getPrerequisites()) {
                if (prereq.skillId().startsWith("any_level_")) continue;
                Skill parent = null;
                for (Skill candidate : skills) {
                    if (candidate.getId().equals(prereq.skillId())) {
                        parent = candidate;
                        break;
                    }
                }
                if (parent == null) continue;
                double pcx = ax + (parent.getGuiX() - parallaxX * PARALLAX_SKILLS + WIDGET_SIZE / 2) * s;
                double pcy = ay + (parent.getGuiY() - parallaxY * PARALLAX_SKILLS + WIDGET_SIZE / 2) * s;
                double px = pcx - cx, py = pcy - cy;
                double norm = Math.sqrt(px * px + py * py);
                if (norm < 0.001) continue;
                double dx = px / norm * LINE_END_OFFSET * s;
                double dy = py / norm * LINE_END_OFFSET * s;
                drawTaperedLine(graphics, pcx - dx, pcy - dy, cx + dx, cy + dy, 5.5 * s, alpha);
            }
        }
    }

    /** Renders the old guis/developer/line.png tapered connector along a segment. */
    private static void drawTaperedLine(GuiGraphics graphics, double x0, double y0, double x1, double y1,
                                        double width, float alpha) {
        double len = Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0));
        if (len < 1) return;
        graphics.pose().pushPose();
        graphics.pose().translate((float) ((x0 + x1) / 2), (float) ((y0 + y1) / 2), 0);
        graphics.pose().last().pose().rotate((float) Math.atan2(y1 - y0, x1 - x0), 0, 0, 1);
        enableAlphaBlend();
        graphics.setColor(1f, 1f, 1f, alpha * 0.45f);
        int w = (int) Math.round(len);
        int h = Math.max(1, (int) Math.round(width));
        graphics.blit(TEX_LINE, -w / 2, -h / 2, w, h, 0, 0, 16, 16, 16, 16);
        graphics.setColor(1f, 1f, 1f, 1f);
        graphics.pose().popPose();
    }

    /** 1.12.2 per-widget hover transit state (StateIdle=0, StateHover=1). */
    private static final class HoverState {
        private boolean hovered = false;
        private double lastTransit = GameTimer.getTime() - 2.0;
    }

    private double hoverScale(Skill skill, boolean hovered) {
        HoverState st = hoverStates.computeIfAbsent(skill.getId(), id -> new HoverState());
        double time = GameTimer.getTime();
        double progress = Math.clamp((time - st.lastTransit) / HOVER_TRANSIT_TIME, 0, 1);
        double scale = st.hovered
                ? lerp(1.0, 1.2, progress)
                : lerp(1.2, 1.0, progress);
        if (progress == 1.0 && st.hovered != hovered) {
            st.hovered = hovered;
            st.lastTransit = time;
        }
        return scale;
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private void drawNode(GuiGraphics graphics, Skill skill, PlayerAbilityData data,
                          double ax, double ay, double s, boolean hovered) {
        boolean learned = data.hasLearnedSkill(skill.getId());
        float alpha = nodeAlpha(skill, data);
        double x = ax + (skill.getGuiX() - parallaxX * PARALLAX_SKILLS) * s;
        double y = ay + (skill.getGuiY() - parallaxY * PARALLAX_SKILLS) * s;
        // 1.12.2 translates to DrawAlign + TotalSize/2 (= WidgetSize/2), scales,
        // then draws every layer relative to that centre. DrawAlign+ICON_ALIGN+ICON_SIZE/2
        // and DrawAlign+PROG_ALIGN+PROG_SIZE/2 both equal the same centre, so socket,
        // outline, icon and proficiency ring share one sub-pixel origin.
        double cx = x + (DRAW_ALIGN + TOTAL_SIZE / 2.0) * s;
        double cy = y + (DRAW_ALIGN + TOTAL_SIZE / 2.0) * s;
        float scale = (float) hoverScale(skill, hovered);

        graphics.pose().pushPose();
        graphics.pose().translate((float) cx, (float) cy, 0);
        if (scale != 1.0f) graphics.pose().scale(scale, scale, 1f);

        enableAlphaBlend();
        // Dark circular skill socket (guis/developer/skill_back.png, alpha=102).
        int backSize = (int) Math.round(TOTAL_SIZE * s);
        graphics.setColor(1f, 1f, 1f, alpha);
        graphics.blit(TEX_SKILL_BACK, -backSize / 2, -backSize / 2,
                backSize, backSize, 0, 0, 128, 128, 128, 128);

        // Grey outline base (skill_outline.png tinted dark).
        int ring = (int) Math.round(PROG_SIZE * s);
        graphics.setColor(0.2f, 0.2f, 0.2f, alpha * 0.6f);
        graphics.blit(TEX_SKILL_OUTLINE, -ring / 2, -ring / 2,
                ring, ring, 0, 0, 128, 128, 128, 128);

        // Skill hint icon, desaturated/dimmed until learned (old shaderMono).
        ResourceLocation icon = skill.getIconLocation();
        if (icon != null) {
            int is = Math.max(1, (int) Math.round(ICON_SIZE * s));
            graphics.setColor(learned ? 1f : 0.72f, learned ? 1f : 0.72f,
                    learned ? 1f : 0.72f, learned ? alpha : alpha * 0.72f);
            graphics.blit(icon, -is / 2, -is / 2, is, is, 0, 0, is, is, is, is);
        }
        graphics.setColor(1f, 1f, 1f, 1f);

        // Radial proficiency ring, filled clockwise in four quarters (approximates skill_progbar shader).
        if (learned) drawProficiencyRing(graphics, -ring / 2, -ring / 2, ring, data.getProficiency(skill.getId()));
        graphics.pose().popPose();
    }

    private static void drawProficiencyRing(GuiGraphics graphics, int x, int y, int ring, float progress) {
        int q = ring / 2;
        int[][] quarters = {
                {64, 0, q, 0},      // top-right
                {64, 64, q, q},     // bottom-right
                {0, 64, 0, q},      // bottom-left
                {0, 0, 0, 0}        // top-left
        };
        enableAlphaBlend();
        for (int i = 0; i < 4; i++) {
            float visible = Math.clamp(progress * 4 - i, 0, 1);
            if (visible <= 0) continue;
            int u = quarters[i][0], v = quarters[i][1];
            int ox = quarters[i][2], oy = quarters[i][3];
            graphics.setColor(1f, 1f, 1f, visible);
            graphics.blit(TEX_SKILL_OUTLINE, x + ox, y + oy, q, q, u, v, q, q, 128, 128);
        }
        graphics.setColor(1f, 1f, 1f, 1f);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (wirelessOverlay != null) return wirelessOverlay.mouseClicked(mouseX, mouseY, button);
        if (overlay != null) {
            overlay.mouseClicked(mouseX, mouseY, button);
            if (overlay.canClose()) {
                if (overlay.shouldRebuild()) rebuildGui();
                else overlay = null;
            }
            return true;
        }
        if (console != null) return super.mouseClicked(mouseX, mouseY, button);
        if (button == 0 && hoveredSkill != null) {
            overlay = new DevOverlay(DevOverlay.Kind.SKILL_VIEW, hoveredSkill,
                    devType, devPos, readOnly, uiScale);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (wirelessOverlay != null && wirelessOverlay.keyPressed(keyCode)) return true;
        if (console != null && console.keyPressed(keyCode)) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (wirelessOverlay != null) return true;
        if (console != null && console.charTyped(chr)) return true;
        return super.charTyped(chr, modifiers);
    }

    /** Keeps the 1.12.2 Power/Sync Rate bars and EXP/level progress live while open. */
    private void refreshLiveStatus() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        PlayerAbilityData data = mc.player.getData(AcademyAttachments.PLAYER_ABILITY);

        List<Skill> skills = data.hasAbility()
                ? SkillRegistry.getSkillsByCategory(data.getCurrentAbility()) : List.of();
        float levelProgress = levelProgress(data, skills);
        ProgressBar abilityBar = component("main/parent_left/panel_ability/logo_progress", ProgressBar.class);
        if (abilityBar != null) abilityBar.progress = Math.max(0.02f, levelProgress);
        setText("main/parent_left/panel_ability/text_exp",
                "EXP " + (int) (levelProgress * 100) + "%");
        setText("main/parent_left/panel_ability/text_level",
                Component.translatable("item.academy.factor_level" + data.getPlayerLevel()).getString());

        if (devType == null) return;
        if (devPos != null && devType != DevMachineType.PORTABLE) {
            setText("main/parent_left/panel_machine/button_wireless/text_nodename", connectedNodeName());
        }
        int curEnergy = energy;
        if (devType == DevMachineType.PORTABLE && devPos == null
                && mc.player.getMainHandItem().getItem() instanceof DeveloperPortable portable) {
            curEnergy = portable.getEnergyStored(mc.player.getMainHandItem());
        }
        ProgressBar power = component("main/parent_left/panel_machine/progress_power", ProgressBar.class);
        if (power != null) power.progress = maxEnergy > 0 ? (double) curEnergy / maxEnergy : 0;
        ProgressBar sync = component("main/parent_left/panel_machine/progress_syncrate", ProgressBar.class);
        if (sync != null) {
            DevelopProgress progress = data.getDevelopProgress();
            sync.progress = progress != null && progress.state == DevelopProgress.DevState.DEVELOPING
                    ? progress.getProgress() : devType.syncRate;
        }
    }

    private static float levelProgress(PlayerAbilityData data, List<Skill> skills) {
        int level = data.getPlayerLevel();
        float sum = 0;
        int count = 0;
        for (Skill skill : skills) {
            if (skill.getLevel() == level) {
                count++;
                if (data.hasLearnedSkill(skill.getId())) sum += data.getProficiency(skill.getId());
            }
        }
        float threshold = count * (level == 4 ? 1.333f : 0.666f);
        return threshold <= 0 ? 0 : Math.min(1f, sum / threshold);
    }
}
