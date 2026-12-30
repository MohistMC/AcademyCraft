package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.DrawTexture;
import cn.lambdalib2.cgui.component.TextBox;
import com.mohistmc.academy.network.SetSkillSlotPacket;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.Skill;
import com.mohistmc.academy.skill.SkillRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

/** Skill slot / preset editor driven by guis/preset_edit.xml (1.12.2 CGUI). */
@OnlyIn(Dist.CLIENT)
public class SkillSlotGui extends AcademyCGuiScreen {

    private int activePreset = 0;

    public SkillSlotGui() {
        super(Component.translatable("ac.gui.preset_edit.name"));
    }

    @Override
    protected void initGui() {
        loadGui("guis/preset_edit.xml");
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        PlayerAbilityData data = mc.player.getData(AcademyAttachments.PLAYER_ABILITY);
        activePreset = data.getCurrentPresetIndex();

        Widget template = widget("template");
        if (template == null) return;
        for (int p = 0; p < PlayerAbilityData.PRESET_COUNT; p++) {
            int preset = p;
            Widget tab = new Widget("preset_tab_" + p);
            tab.transform().x = p * 29;
            tab.transform().y = -30;
            tab.transform().width = 27;
            tab.transform().height = 12;
            TextBox tb = new TextBox();
            tb.fontSize = 8;
            tb.color = 0xFF00BCD4;
            tb.setContent(Component.translatable("ac.gui.preset_edit.tag", p + 1).getString());
            tab.addComponent(tb);
            tab.listenClick(() -> {
                activePreset = preset;
                refresh();
            });
            template.addWidget(tab);
        }

        for (int slot = 0; slot < 4; slot++) {
            int s = slot;
            String card = "template/" + slot;
            Widget w = widget(card);
            if (w == null) continue;
            w.listenClick(() -> cycleSlotSkill(s, 0));
            w.listenRightClick(button -> cycleSlotSkill(s, 1));
        }
        refresh();
    }

    private void cycleSlotSkill(int slot, int mode) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        PlayerAbilityData data = mc.player.getData(AcademyAttachments.PLAYER_ABILITY);
        List<String> learned = new ArrayList<>();
        if (data.getCurrentAbility() != null) {
            for (Skill skill : SkillRegistry.getSkillsByCategory(data.getCurrentAbility())) {
                if (data.hasLearnedSkill(skill.getId())) learned.add(skill.getId());
            }
        }
        String cur = data.getSlotSkillId(activePreset, slot);
        String next;
        if (mode == 1) {
            next = "";
        } else {
            int idx = learned.indexOf(cur);
            next = idx + 1 < learned.size() ? learned.get(idx + 1) : "";
        }
        PacketDistributor.sendToServer(new SetSkillSlotPacket(activePreset, slot, next));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        refresh();
    }

    private void refresh() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        PlayerAbilityData data = mc.player.getData(AcademyAttachments.PLAYER_ABILITY);
        setText("background", Component.translatable("ac.gui.preset_edit.name").getString());
        setText("template/title", Component.translatable("ac.gui.preset_edit.tag", activePreset + 1).getString());
        for (int slot = 0; slot < 4; slot++) {
            String id = data.getSlotSkillId(activePreset, slot);
            Skill skill = id == null ? null : SkillRegistry.getSkill(id);
            String card = "template/" + slot;
            Widget cardWidget = widget(card);
            DrawTexture selected = cardWidget == null ? null : cardWidget.getComponent(DrawTexture.class);
            if (selected != null) selected.enabled = skill != null;
            Widget icon = widget(card + "/icon");
            if (icon != null) {
                DrawTexture dt = icon.getComponent(DrawTexture.class);
                if (dt != null) dt.setTexture(skill == null ? null : skill.getIconLocation());
            }
            setText(card + "/text", skill == null
                    ? Component.translatable("gui.academy.skill.empty_slot").getString()
                    : Component.translatable(skill.getTranslationKey()).getString());
        }
    }
}
