package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.CGUIComponent;
import cn.lambdalib2.cgui.component.DrawTexture;
import cn.lambdalib2.cgui.component.TextBox;
import cn.lambdalib2.cgui.component.Tint;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.ui.layout.PresetEditLayout;
import com.mohistmc.academy.network.SetSkillSlotPacket;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.Skill;
import com.mohistmc.academy.skill.SkillPreset;
import com.mohistmc.academy.skill.SkillRegistry;
import com.mohistmc.academy.skill.SkillType;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Preset edit screen, ported from 1.12.2 cn.academy.client.auxgui.PresetEditUI.
 * Four CGUI pages slide horizontally; the active page is centred, the rest are dimmed and scaled.
 */
@OnlyIn(Dist.CLIENT)
public class SkillSlotGui extends AcademyCGuiScreen {

    private static final double STEP = 125;
    private static final double TRANSIT_TIME = 0.35;
    private static final int MAX_ALPHA = 255;
    private static final int MIN_ALPHA = 76; // Colors.f2i(0.3f)
    private static final float MAX_SCALE = 1.0f;
    private static final float MIN_SCALE = 0.8f;

    private static final int COLOR_BACK = 0xC8313131;  // (49, 49, 49, 200)
    private static final int COLOR_WHITE = 0x99FFFFFF; // (1, 1, 1, 0.6)
    private static final int COLOR_GLOW = 0x33FFFFFF;  // (1, 1, 1, 0.2)

    private static final int MAX_PER_ROW = 4;
    private static final float MARGIN = 2.5f;
    private static final float SIZE = 15f;
    private static final float ITEM_STEP = SIZE + 3f;

    private static final ResourceLocation TEX_EMPTY =
            res("textures/null.png");
    private static final ResourceLocation TEX_CANCEL =
            res("textures/guis/preset_settings/cancel.png");
    private static final ResourceLocation GLOW_LEFT = res("textures/guis/glow_left.png");
    private static final ResourceLocation GLOW_RIGHT = res("textures/guis/glow_right.png");
    private static final ResourceLocation GLOW_UP = res("textures/guis/glow_up.png");
    private static final ResourceLocation GLOW_DOWN = res("textures/guis/glow_down.png");
    private static final ResourceLocation GLOW_RU = res("textures/guis/glow_ru.png");
    private static final ResourceLocation GLOW_RD = res("textures/guis/glow_rd.png");
    private static final ResourceLocation GLOW_LU = res("textures/guis/glow_lu.png");
    private static final ResourceLocation GLOW_LD = res("textures/guis/glow_ld.png");

    private final PresetEditLayout layout = new PresetEditLayout();
    private final Widget[] pages = new Widget[PlayerAbilityData.PRESET_COUNT];
    private final int[] pageAlpha = new int[PlayerAbilityData.PRESET_COUNT];

    private Widget template;
    private Widget selector;

    // lastActive is the preset ID before the transition.
    private int lastActive;
    private int active;

    private boolean transiting;
    private double transitStartTime;
    private double transitProgress;

    private int lastMouseLocalX;
    private int lastMouseLocalY;

    public SkillSlotGui() {
        super(Component.translatable("ac.gui.preset_edit.name"));
        this.screenSpaceRoot = true;
    }

    @Override
    protected int dimColor() {
        // 1.12.2 RenderUtils.drawBlackout(): black at 0.7 alpha.
        return 0xB3000000;
    }

    private static ResourceLocation res(String path) {
        return ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, path);
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    private String local(String key) {
        return Component.translatable("ac.gui.preset_edit." + key).getString();
    }

    private PlayerAbilityData data() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? null : mc.player.getData(AcademyAttachments.PLAYER_ABILITY);
    }

    @Override
    protected void initGui() {
        screenSpaceRoot = true;
        installLayout(layout);
        template = layout.template.widget();
        if (template == null) return;
        gui.root.removeWidget("template");

        for (int i = 0; i < PlayerAbilityData.PRESET_COUNT; i++) {
            Widget page = template.copy();
            page.name = String.valueOf(i);
            setText(page, "title", local("tag") + (i + 1));

            for (int j = 0; j < SkillPreset.SLOT_COUNT; j++) {
                int pageId = i;
                int keyId = j;
                Widget card = page.getWidget(String.valueOf(j));
                if (card == null) continue;
                card.addComponent(new SlotHighlight(pageId));
                card.listenClick(() -> onSlotClick(pageId, keyId));
            }

            pages[i] = page;
            gui.addWidget(page);
        }

        resetAll();
    }

    private void resetAll() {
        updateInfo();
        updatePosForeground();
    }

    private void updateInfo() {
        for (int i = 0; i < PlayerAbilityData.PRESET_COUNT; i++) {
            updatePage(i);
        }
    }

    private void updatePage(int pageId) {
        PlayerAbilityData data = data();
        Widget page = pages[pageId];
        if (data == null || page == null) return;
        for (int j = 0; j < SkillPreset.SLOT_COUNT; j++) {
            String skillId = data.getSlotSkillId(pageId, j);
            Skill skill = skillId == null ? null : SkillRegistry.getSkill(skillId);
            Widget card = page.getWidget(String.valueOf(j));
            if (card == null) continue;

            Widget icon = card.getWidget("icon");
            if (icon != null) {
                DrawTexture dt = icon.getComponent(DrawTexture.class);
                if (dt != null) dt.texture = skill == null ? TEX_EMPTY : skill.getIconLocation();
            }
            Widget text = card.getWidget("text");
            if (text != null) {
                TextBox box = text.getComponent(TextBox.class);
                if (box != null) {
                    box.setContent(skill == null ? ""
                            : Component.translatable(skill.getTranslationKey()).getString());
                }
            }
        }
    }

    private static void setText(Widget root, String path, String text) {
        Widget w = root.getWidget(path);
        if (w == null) return;
        TextBox box = w.getComponent(TextBox.class);
        if (box != null) box.setContent(text);
    }

    private double getXFor(int i, int activeId) {
        return i == activeId ? 0 : STEP * (i - activeId);
    }

    private void updatePosForeground() {
        for (int i = 0; i < PlayerAbilityData.PRESET_COUNT; i++) {
            Widget page = pages[i];
            if (page == null) continue;
            page.transform().x = getXFor(i, active);
            pageAlpha[i] = i == active ? MAX_ALPHA : MIN_ALPHA;
            page.transform().scale = i == active ? MAX_SCALE : MIN_SCALE;
            applyPageAlpha(i);
        }
    }

    private void applyPageAlpha(int pageId) {
        Widget page = pages[pageId];
        if (page == null) return;
        int alpha = pageAlpha[pageId];
        DrawTexture bg = page.getComponent(DrawTexture.class);
        if (bg != null) bg.color = withAlpha(bg.color, alpha);

        // 1.12.2 AlphaAssign was attached to the page's grandchildren (slot icon and text only).
        for (int j = 0; j < SkillPreset.SLOT_COUNT; j++) {
            Widget card = page.getWidget(String.valueOf(j));
            if (card == null) continue;
            Widget icon = card.getWidget("icon");
            if (icon != null) {
                DrawTexture dt = icon.getComponent(DrawTexture.class);
                if (dt != null) dt.color = withAlpha(dt.color, alpha);
            }
            Widget text = card.getWidget("text");
            if (text != null) {
                TextBox box = text.getComponent(TextBox.class);
                if (box != null) box.color = withAlpha(box.color, alpha);
            }
        }
    }

    private void startTransit(int to) {
        closeSelector();
        lastActive = active;
        active = to;
        transiting = true;
        transitStartTime = System.nanoTime() / 1e9;
        transitProgress = 0;
    }

    private void updateTransit() {
        double deltaTime = System.nanoTime() / 1e9 - transitStartTime;
        transitProgress = Math.min(1.0, deltaTime / TRANSIT_TIME);

        for (int i = 0; i < PlayerAbilityData.PRESET_COUNT; i++) {
            Widget page = pages[i];
            if (page == null) continue;
            double x0 = getXFor(i, lastActive);
            double x1 = getXFor(i, active);
            double dx = lerp(x0, x1, transitProgress);
            int alpha;
            float scale;
            if (i == lastActive) {
                alpha = (int) lerp(MAX_ALPHA, MIN_ALPHA, transitProgress);
                scale = (float) lerp(MAX_SCALE, MIN_SCALE, transitProgress);
            } else if (i == active) {
                alpha = (int) lerp(MIN_ALPHA, MAX_ALPHA, transitProgress);
                scale = (float) lerp(MIN_SCALE, MAX_SCALE, transitProgress);
            } else {
                alpha = MIN_ALPHA;
                scale = MIN_SCALE;
            }
            page.transform().x = dx;
            page.transform().scale = scale;
            pageAlpha[i] = alpha;
            applyPageAlpha(i);
        }

        if (transitProgress == 1.0) {
            transiting = false;
            updatePosForeground();
        }
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private void onSlotClick(int pageId, int keyId) {
        if (selector != null) {
            closeSelector();
        } else if (pageId == active) {
            openSelector(keyId);
        } else {
            startTransit(pageId);
        }
    }

    private void onEditSlot(int keyId, String skillId) {
        PlayerAbilityData data = data();
        if (data == null) return;
        if (skillId == null || skillId.isEmpty()) {
            data.clearSlot(active, keyId);
            PacketDistributor.sendToServer(new SetSkillSlotPacket(active, keyId, ""));
        } else {
            data.setSlot(active, keyId, skillId);
            PacketDistributor.sendToServer(new SetSkillSlotPacket(active, keyId, skillId));
        }
        updatePage(active);
    }

    private void openSelector(int keyId) {
        PlayerAbilityData data = data();
        if (data == null) return;

        List<SelectionProvider> providers = new ArrayList<>();
        providers.add(new SelectionProvider(null, TEX_CANCEL, local("skill_remove")));

        if (data.getCurrentAbility() != null) {
            Set<String> used = new HashSet<>();
            SkillPreset preset = data.getPreset(active);
            for (int s = 0; s < SkillPreset.SLOT_COUNT; s++) {
                String id = preset.getSlot(s);
                if (id != null) used.add(id);
            }
            for (Skill skill : SkillRegistry.getSkillsByCategory(data.getCurrentAbility())) {
                if (skill.getType() != SkillType.ACTIVE) continue;
                if (!data.hasLearnedSkill(skill.getId())) continue;
                if (used.contains(skill.getId())) continue;
                providers.add(new SelectionProvider(skill.getId(), skill.getIconLocation(),
                        Component.translatable(skill.getTranslationKey()).getString()));
            }
        }

        int available = providers.size() - 1;
        double height = MARGIN * 2 + SIZE + ITEM_STEP * (ldiv(providers.size(), MAX_PER_ROW) - 1);
        double width = available < MAX_PER_ROW
                ? MARGIN * 2 + SIZE + ITEM_STEP * (providers.size() - 1)
                : MARGIN * 2 + SIZE + ITEM_STEP * (MAX_PER_ROW - 1);

        Widget sel = new Widget("selector");
        sel.transform().x = lastMouseLocalX;
        sel.transform().y = lastMouseLocalY;
        sel.transform().width = width;
        sel.transform().height = height;
        sel.addComponent(new SelectorPanel(providers));

        for (int i = 0; i < providers.size(); i++) {
            int row = i / MAX_PER_ROW;
            int col = i % MAX_PER_ROW;
            SelectionProvider selection = providers.get(i);

            Widget single = new Widget("_sel" + i);
            single.transform().x = MARGIN + col * ITEM_STEP;
            single.transform().y = MARGIN + row * ITEM_STEP;
            single.transform().width = SIZE;
            single.transform().height = SIZE;

            DrawTexture tex = new DrawTexture();
            tex.texture = selection.texture;
            tex.color = 0xFFFFFFFF;
            single.addComponent(tex);

            Tint tint = new Tint();
            tint.idleColor = 0x00FFFFFF;  // monoBlend(1, 0)
            tint.hoverColor = 0x33FFFFFF; // monoBlend(1, 0.2)
            tint.affectTexture = false;
            single.addComponent(tint);

            single.listenClick(() -> {
                onEditSlot(keyId, selection.skillId);
                closeSelector();
            });
            sel.addWidget(single);
        }

        selector = sel;
        gui.addWidget(selector);
    }

    private void closeSelector() {
        if (selector != null) {
            gui.root.removeWidget("selector");
            selector = null;
        }
    }

    private static int ldiv(int a, int b) {
        return a % b == 0 ? a / b : a / b + 1;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        double[] local = toLocal(mouseX, mouseY);
        lastMouseLocalX = (int) local[0];
        lastMouseLocalY = (int) local[1];
        if (transiting) {
            updateTransit();
        } else {
            updatePosForeground();
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double[] local = toLocal(mouseX, mouseY);
        lastMouseLocalX = (int) local[0];
        lastMouseLocalY = (int) local[1];
        if (button == 0) {
            return !transiting && super.mouseClicked(mouseX, mouseY, button);
        }
        return false;
    }

    /** 1.12.2 HintHandler: hover highlight on the active page's slot card. */
    private class SlotHighlight extends CGUIComponent {
        private final int pageId;

        SlotHighlight(int pageId) {
            this.pageId = pageId;
            this.zLevel = -1;
        }

        @Override
        public void draw(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            if (widget == null) return;
            DrawTexture dt = widget.getComponent(DrawTexture.class);
            if (dt == null) return;
            dt.enabled = !transiting && pageId == active && widget.isHovered();
            dt.color = withAlpha(dt.color, pageAlpha[pageId]);
        }
    }

    private record SelectionProvider(String skillId, ResourceLocation texture, String hint) {}

    /** 1.12.2 Selector panel: glow border, dark background and hover hint label above. */
    private class SelectorPanel extends CGUIComponent {

        private final List<SelectionProvider> providers;

        SelectorPanel(List<SelectionProvider> providers) {
            this.providers = providers;
        }

        @Override
        public void draw(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            if (widget == null || widget.transform() == null) return;
            double width = widget.transform().width;
            double height = widget.transform().height;

            drawGlow(graphics, 0, 0, width, height, 1, COLOR_WHITE);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            graphics.fill(0, 0, (int) Math.round(width), (int) Math.round(height), COLOR_BACK);

            String str = local("skill_select");
            double lx = mouseX - widget.absX;
            double ly = mouseY - widget.absY;
            for (int i = 0; i < providers.size(); i++) {
                double ix = MARGIN + (i % MAX_PER_ROW) * ITEM_STEP;
                double iy = MARGIN + (i / MAX_PER_ROW) * ITEM_STEP;
                if (lx >= ix && lx < ix + SIZE && ly >= iy && ly < iy + SIZE) {
                    str = providers.get(i).hint;
                    break;
                }
            }

            int fontSize = 9;
            float len = Minecraft.getInstance().font.width(str) * (fontSize / 9f);
            double lw = len + 6;

            graphics.pose().pushPose();
            graphics.pose().translate(0f, -13.5f, 0f);
            graphics.fill(0, 0, (int) Math.ceil(lw), 12, COLOR_BACK);
            graphics.pose().popPose();
            drawGlow(graphics, 0, -13.5, lw, 11.5, 1, COLOR_GLOW);

            graphics.pose().pushPose();
            graphics.pose().translate(3f, -12f, 0f);
            graphics.pose().scale(fontSize / 9f, fontSize / 9f, 1f);
            graphics.drawString(Minecraft.getInstance().font, str, 0, 0, 0xFFBBBBBB, false);
            graphics.pose().popPose();
            graphics.setColor(1f, 1f, 1f, 1f);
        }
    }

    private static void drawGlow(GuiGraphics graphics, double x, double y, double width, double height,
                                 double size, int color) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        float a = ((color >>> 24) & 0xFF) / 255f;
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        graphics.setColor(r, g, b, a);
        glowBlit(graphics, GLOW_LEFT, x - size, y, size, height, 32, 166);
        glowBlit(graphics, GLOW_RIGHT, x + width, y, size, height, 32, 166);
        glowBlit(graphics, GLOW_UP, x, y - size, width, size, 166, 32);
        glowBlit(graphics, GLOW_DOWN, x, y + height, width, size, 166, 32);
        glowBlit(graphics, GLOW_RU, x + width, y - size, size, size, 32, 32);
        glowBlit(graphics, GLOW_RD, x + width, y + height, size, size, 32, 32);
        glowBlit(graphics, GLOW_LU, x - size, y - size, size, size, 32, 32);
        glowBlit(graphics, GLOW_LD, x - size, y + height, size, size, 32, 32);
        graphics.setColor(1f, 1f, 1f, 1f);
    }

    private static void glowBlit(GuiGraphics graphics, ResourceLocation tex,
                                 double x, double y, double w, double h, int texW, int texH) {
        graphics.blit(tex, (int) Math.round(x), (int) Math.round(y),
                (int) Math.round(w), (int) Math.round(h), 0f, 0f, texW, texH, texW, texH);
    }
}
