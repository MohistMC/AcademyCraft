package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.TextBox;
import com.mohistmc.academy.client.KeyInputHandler;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Settings driven by guis/settings.xml (1.12.2 CGUI framework). */
@OnlyIn(Dist.CLIENT)
public class SettingsAppGui extends AcademyCGuiScreen {

    public SettingsAppGui() {
        super(Component.translatable("item.academy.app_settings"));
    }

    @Override
    protected void initGui() {
        loadGui("guis/settings.xml");
        Widget main = widget("main");
        if (main == null) return;

        StringBuilder sb = new StringBuilder(Component.translatable("gui.academy.settings.keys").getString());
        sb.append("\n").append(Component.translatable("gui.academy.settings.slot_gui").getString())
                .append(": ").append(KeyInputHandler.OPEN_SKILL_SLOT.getTranslatedKeyMessage().getString());
        sb.append("\n").append(Component.translatable("gui.academy.settings.toggle_ability").getString())
                .append(": ").append(KeyInputHandler.TOGGLE_ABILITY.getTranslatedKeyMessage().getString());
        sb.append("\n").append(Component.translatable("gui.academy.settings.switch_preset").getString())
                .append(": ").append(KeyInputHandler.SWITCH_PRESET.getTranslatedKeyMessage().getString());
        KeyMapping[] keys = KeyInputHandler.getSkillKeys();
        for (int i = 0; i < keys.length; i++) {
            sb.append("\n").append(Component.translatable("gui.academy.settings.slot", i + 1).getString())
                    .append(": ").append(keys[i].getTranslatedKeyMessage().getString());
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            PlayerAbilityData data = mc.player.getData(AcademyAttachments.PLAYER_ABILITY);
            sb.append("\n").append(Component.translatable("gui.academy.settings.ability_info").getString());
            sb.append("\n").append(Component.translatable("gui.academy.settings.current_ability").getString())
                    .append(": ").append(Component.translatable(data.hasAbility()
                    ? data.getCurrentAbility().getTranslationKey() : "gui.academy.settings.no_ability").getString());
            sb.append("\n").append(Component.translatable("gui.academy.settings.ability_level").getString())
                    .append(": Lv.").append(data.getPlayerLevel());
            sb.append("\n").append(Component.translatable("gui.academy.settings.cp").getString())
                    .append(": ").append(String.format("%.0f / %.0f", data.getCurrentCp(), data.getMaxCp()));
            sb.append("\n").append(Component.translatable("gui.academy.settings.learned").getString())
                    .append(": ").append(data.getLearnedSkills().size());
        }
        Widget list = widget("main/panel_config/zone_elementlist") != null
                ? widget("main/panel_config/zone_elementlist") : main;
        TextBox box = list.getComponent(TextBox.class);
        if (box == null) {
            box = new TextBox();
            list.addComponent(box);
        }
        box.fontSize = 10;
        box.setContent(sb.toString());
        double scale = main.transform().scale;
        Widget hudBtn = new Widget("hud_layout_btn");
        hudBtn.transform().x = 20;
        hudBtn.transform().y = 800;
        hudBtn.transform().width = 610;
        hudBtn.transform().height = 60;
        TextBox hb = new TextBox();
        hb.fontSize = (float) (10 / Math.max(0.2, scale));
        hb.color = 0xFF00BCD4;
        hb.setContent(Component.translatable("gui.academy.hud.edit").getString());
        hudBtn.addComponent(hb);
        hudBtn.listenClick(() -> Minecraft.getInstance().setScreen(new HudLayoutGui()));
        main.addWidget(hudBtn);
        bind("main", this::backToTerminal);
    }
}
