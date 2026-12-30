package com.mohistmc.academy.client.gui;
import cn.lambdalib2.auxgui.AuxGui;
import cn.lambdalib2.auxgui.AuxGuiHandler;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.KeyInputHandler;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.Skill;
import com.mohistmc.academy.skill.SkillPreset;
import com.mohistmc.academy.skill.SkillRegistry;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * 技能 HUD — 参照旧版 KeyHintUI，仅显示按键+图标+冷却遮罩。
 */
@OnlyIn(Dist.CLIENT)
public class AbilityHudOverlay extends AuxGui {
    public static final AbilityHudOverlay INSTANCE = new AbilityHudOverlay();
    static { AuxGuiHandler.register(INSTANCE); }


    private static final ResourceLocation TEX_ICON_BACK =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/key_hint/icon_back.png");

    private static final int ICON_SIZE = 18;
    private static final int SLOT_SPACING = 6;
    private static final int MARGIN = 12;

    public void draw(GuiGraphics graphics, int w, int h, float partialTick) {

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || mc.options.hideGui) return;

        HudLayoutConfig.Element layout = HudLayoutConfig.get("ability");
        if (!layout.enabled) return;

        PlayerAbilityData data = mc.player.getData(AcademyAttachments.PLAYER_ABILITY);
        if (!data.hasAbility() || !data.isAbilityActive()) return;

        GuiGraphics g = graphics;
        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();

        SkillPreset preset = data.getCurrentPreset();
        KeyMapping[] keys = KeyInputHandler.getSkillKeys();

        // 收集有技能的槽位
        List<Integer> activeSlots = new ArrayList<>();
        for (int i = 0; i < SkillPreset.SLOT_COUNT; i++) {
            if (preset.getSlot(i) != null) activeSlots.add(i);
        }
        if (activeSlots.isEmpty()) return;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        int totalH = activeSlots.size() * (ICON_SIZE + 6) - 6;
        int x = screenW - ICON_SIZE - MARGIN + layout.offsetX;
        int y = screenH / 2 - totalH / 2 + layout.offsetY;

        for (int idx = 0; idx < activeSlots.size(); idx++) {
            int slot = activeSlots.get(idx);
            int iy = y + idx * (ICON_SIZE + 6 + SLOT_SPACING);
            String skillId = preset.getSlot(slot);

            // 按键标签（左侧小字）
            String keyLabel = slot < keys.length
                    ? keys[slot].getTranslatedKeyMessage().getString() : "?";
            int labelW = mc.font.width(keyLabel);
            int labelX = x - labelW - 6;
            int labelY = iy + (ICON_SIZE - mc.font.lineHeight) / 2;
            g.drawString(mc.font, keyLabel, labelX, labelY, 0xFF4488CC, false);

            // 图标背景
            g.blit(TEX_ICON_BACK, x, iy, 0, 0, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);

            // 图标 + 冷却遮罩
            if (skillId != null) {
                Skill skill = SkillRegistry.getSkill(skillId);
                if (skill != null) {
                    ResourceLocation icon = skill.getIconLocation();
                    // 图标在背景内居中 (1px padding)
                    int iconPad = 1;
                    g.blit(icon, x + iconPad, iy + iconPad, 0, 0, 16, 16, 16, 16);

                    // 冷却遮罩 — 原版风格：从上往下覆盖，随冷却减少向上收缩
                    int cdTicks = data.getCooldownTicks(skillId);
                    if (cdTicks > 0) {
                        int maxCd = data.getMaxCooldownTicks(skillId);
                        float cdProgress = maxCd > 0 ? (float) cdTicks / maxCd : 0;
                        // cdProgress: 0=冷却完毕, 1=冷却刚开始
                        // 遮罩从顶部向下覆盖，高度 = 剩余冷却比例
                        int cdH = (int) (ICON_SIZE * cdProgress);
                        if (cdH > 0) {
                            g.fill(x, iy, x + ICON_SIZE, iy + cdH, 0xAA000000);
                        }
                    }
                }
            }
        }
    }
}
