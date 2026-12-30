package com.mohistmc.academy.client.gui;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.network.DevelopLevelPacket;
import com.mohistmc.academy.network.LearnSkillPacket;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.Skill;
import com.mohistmc.academy.skill.develop.DevelopManager;
import com.mohistmc.academy.skill.develop.DevelopProgress;
import com.mohistmc.academy.world.block.DevMachineType;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/** 1.12.2 DeveloperUI levelUpArea and skillViewArea dark overlay pages. */
public class DevOverlay {

    public enum Kind { LEVEL_UP, SKILL_VIEW }

    private static final ResourceLocation TEX_BUTTON =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/developer/button.png");
    private static final ResourceLocation TEX_SKILL_BACK =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/developer/skill_back.png");
    private static final ResourceLocation TEX_VIEW_OUTLINE =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/developer/skill_view_outline.png");
    private static final ResourceLocation TEX_VIEW_GLOW =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/developer/skill_view_outline_glow.png");
    private final Kind kind;
    private final Skill skill;
    private final DevMachineType devType;
    private final BlockPos devPos;
    private final boolean readOnly;
    private final float s;

    private String hint;
    private String message;
    private double progress;
    private boolean canClose = true;
    private boolean shouldRebuild = false;
    private boolean buttonVisible = true;
    private int buttonX, buttonY, buttonW, buttonH;

    public DevOverlay(Kind kind, Skill skill, DevMachineType devType, BlockPos devPos,
                      boolean readOnly, float uiScale) {
        this.kind = kind;
        this.skill = skill;
        this.devType = devType;
        this.devPos = devPos;
        this.readOnly = readOnly;
        this.s = Math.max(0.6f, uiScale);
        this.hint = localized("level_question");
    }

    private static String localized(String key, Object... args) {
        return Component.translatable("gui.academy.skill_tree." + key, args).getString();
    }

    /** Renders the full-screen dark cover and centered overlay contents. */
    public void render(GuiGraphics graphics, Font font, int screenW, int screenH) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.fill(0, 0, screenW, screenH, 0x80000000);
        Minecraft mc = Minecraft.getInstance();
        PlayerAbilityData data = mc.player == null ? null
                : mc.player.getData(AcademyAttachments.PLAYER_ABILITY);
        if (data == null) return;

        DevelopProgress dev = data.getDevelopProgress();
        if (dev != null) {
            switch (dev.state) {
                case DEVELOPING -> {
                    progress = dev.getProgress();
                    String pct = (int) (progress * 100) + "%";
                    if (kind == Kind.LEVEL_UP) hint = localized("progress") + " " + pct;
                    else message = localized("console.progress", pct);
                }
                case DONE -> {
                    progress = 1;
                    hint = localized("dev_successful");
                    message = localized("dev_successful");
                    canClose = true;
                    shouldRebuild = true;
                }
                case FAILED -> {
                    hint = localized("dev_failed");
                    message = localized("dev_failed");
                    canClose = true;
                }
                default -> { }
            }
        }

        int cx = screenW / 2;
        int cy = screenH / 2;
        int iconSize = (int) Math.round(50 * s);
        int bx = cx - iconSize / 2;
        int by = cy - (int) Math.round(75 * s);

        // Draw 50x50 circular action icon with progress ring (1.21.2 alpha blending + full UV).
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(TEX_SKILL_BACK, bx, by, iconSize, iconSize, 0, 0, 128, 128, 128, 128);
        ResourceLocation icon = iconTexture(data);
        int iconInset = (int) Math.round(11.5 * s);
        int inner = iconSize - iconInset * 2;
        graphics.blit(icon, bx + iconInset, by + iconInset, inner, inner, 0, 0, inner, inner, inner, inner);
        ResourceLocation ring = progress >= 1 ? TEX_VIEW_GLOW : TEX_VIEW_OUTLINE;
        graphics.setColor(1f, 1f, 1f, (float) Math.max(0.05, progress));
        graphics.blit(ring, bx, by, iconSize, iconSize, 0, 0, 128, 128, 128, 128);
        graphics.setColor(1f, 1f, 1f, 1f);

        int y = by + iconSize + (int) Math.round(8 * s);
        if (kind == Kind.LEVEL_UP) {
            drawCentered(graphics, font, localized("uplevel",
                    Component.translatable("item.academy.factor_level" + (data.getPlayerLevel() + 1)).getString()),
                    cx, y, 0xFFFFFFFF, s);
            y += (int) Math.round(13 * s);
            int cost = estLevelCost(data);
            drawCentered(graphics, font, localized("req") + " " + cost + " IF", cx, y, 0xFFFFFFFF, s);
            y += (int) Math.round(12 * s);
            drawCentered(graphics, font, hint, cx, y, 0xFFFFFFFF, s);
        } else {
            boolean learned = skill != null && data.hasLearnedSkill(skill.getId());
            String title = skill == null ? "" : Component.translatable(skill.getTranslationKey()).getString();
            drawCentered(graphics, font, learned ? title : title + " (LV " + skill.getLevel() + ")",
                    cx, y, 0xFFFFFFFF, s * 1.3f);
            y += (int) Math.round(14 * s);
            if (learned) {
                drawCentered(graphics, font, localized("skill_exp")
                        + (int) (data.getProficiency(skill.getId()) * 100) + "%",
                        cx, y, 0xFFA1E1FF, s);
                y += (int) Math.round(12 * s);
                String desc = Component.translatable(skill.getDescKey()).getString();
                if (!desc.equals(skill.getDescKey())) {
                    // 1.12.2 Font.drawSeperated(..., widthLimit=200, fontSize=9)
                    for (String line : wrapText(font, desc, Math.round(200 * s))) {
                        drawCentered(graphics, font, line, cx, y, 0xFFDDDDDD, s * 0.85f);
                        y += (int) Math.round(10 * s);
                    }
                }
            } else {
                drawCentered(graphics, font, localized("skill_not_learned"), cx, y, 0xFFFF5555, s);
                y += (int) Math.round(14 * s);
                int cost = devType == null ? 0 : devType.getLearnCost(skill.getLevel());
                if (devType != null && !readOnly) {
                    drawCentered(graphics, font, localized("req") + " " + cost + " IF",
                            cx, y, 0xAAFFFFFF, s);
                    y += (int) Math.round(12 * s);
                    drawCentered(graphics, font, message == null
                            ? localized("learn_question", cost) : message,
                            cx, y, 0xAAFFFFFF, s);
                    y += (int) Math.round(14 * s);
                } else if (message != null) {
                    drawCentered(graphics, font, message, cx, y, 0xAAFFFFFF, s);
                    y += (int) Math.round(14 * s);
                }
            }
        }

        if (buttonVisible && devType != null && !readOnly) {
            buttonW = (int) Math.round(32 * s);
            buttonH = (int) Math.round(16 * s);
            buttonX = cx - buttonW / 2;
            buttonY = y + (int) Math.round(4 * s);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            graphics.blit(TEX_BUTTON, buttonX, buttonY, buttonW, buttonH,
                    0, 0, 64, 32, 64, 32);
        }
    }

    /** Wraps description text to the 1.12.2 drawSeperated width limit. */
    private static List<String> wrapText(Font font, String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            cur.append(text.charAt(i));
            if (font.width(cur.toString()) >= maxWidth) {
                lines.add(cur.toString());
                cur.setLength(0);
            }
        }
        if (!cur.isEmpty()) lines.add(cur.toString());
        return lines;
    }

    private ResourceLocation iconTexture(PlayerAbilityData data) {
        if (kind == Kind.LEVEL_UP) {
            return ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID,
                    "textures/abilities/condition/any" + Math.min(5, data.getPlayerLevel() + 1) + ".png");
        }
        ResourceLocation icon = skill == null ? null : skill.getIconLocation();
        return icon == null ? TEX_SKILL_BACK : icon;
    }

    private static void drawCentered(GuiGraphics graphics, Font font, String text,
                                     int cx, int y, int color, float s) {
        if (text == null || text.isEmpty()) return;
        int w = (int) Math.ceil(font.width(text) * s);
        graphics.pose().pushPose();
        graphics.pose().translate(cx - w / 2f, y, 0);
        graphics.pose().scale(s, s, 1f);
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    /** Returns true if the click was consumed by this overlay. */
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return true;
        if (buttonVisible && devType != null && !readOnly
                && mouseX >= buttonX && mouseX < buttonX + buttonW
                && mouseY >= buttonY && mouseY < buttonY + buttonH) {
            onClickButton();
            return true;
        }
        if (canClose) {
            // Signalled to SkillTreeGui by returning true; caller closes/rebuilds the overlay.
            return true;
        }
        return true;
    }

    public boolean shouldRebuild() { return shouldRebuild; }
    public boolean canClose() { return canClose; }

    private void onClickButton() {
        Minecraft mc = Minecraft.getInstance();
        PlayerAbilityData data = mc.player == null ? null
                : mc.player.getData(AcademyAttachments.PLAYER_ABILITY);
        if (data == null) return;

        if (kind == Kind.LEVEL_UP) {
            if (getAvailableEnergy() < estLevelCost(data)) {
                hint = localized("noenergy");
                return;
            }
            PacketDistributor.sendToServer(new DevelopLevelPacket(
                    devType.ordinal(), devPos == null ? Optional.empty() : Optional.of(devPos)));
        } else {
            if (skill == null) return;
            int cost = devType.getLearnCost(skill.getLevel());
            if (getAvailableEnergy() < cost) {
                message = localized("noenergy");
                return;
            }
            if (skill.getLevel() > data.getPlayerLevel()) {
                message = localized("level_fail", skill.getLevel());
                return;
            }
            if (!data.canLearnSkill(skill)) {
                message = localized("condition_fail");
                return;
            }
            PacketDistributor.sendToServer(new LearnSkillPacket(
                    skill.getId(), devType.ordinal(), devPos == null ? Optional.empty() : Optional.of(devPos)));
        }
        buttonVisible = false;
        canClose = false;
    }

    private int estLevelCost(PlayerAbilityData data) {
        return devType == null ? 0 : devType.cps * (5 * (data.getPlayerLevel() + 1));
    }

    private int getAvailableEnergy() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || devType == null) return 0;
        return DevelopManager.getAvailableEnergy(mc.player, devType, devPos);
    }
}
