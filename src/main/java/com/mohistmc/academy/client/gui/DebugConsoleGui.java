package com.mohistmc.academy.client.gui;

import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.Skill;
import com.mohistmc.academy.skill.SkillRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.lwjgl.glfw.GLFW;

/** Debug Console driven by guis/rework/page_config.xml (1.12.2 CGUI framework). */
@OnlyIn(Dist.CLIENT)
public class DebugConsoleGui extends AcademyCGuiScreen {

    private boolean showSkills = false;

    public DebugConsoleGui() {
        super(Component.translatable("gui.academy.debug.title"));
    }

    @Override
    protected void initGui() {
        loadGui("guis/rework/page_config.xml");
        updateContent();
    }

    private void updateContent() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        PlayerAbilityData data = mc.player.getData(AcademyAttachments.PLAYER_ABILITY);
        String status = Component.translatable("gui.academy.debug.status").getString();
        if (showSkills) {
            StringBuilder sb = new StringBuilder(Component.translatable("gui.academy.debug.skills").getString());
            if (data.hasAbility()) {
                for (Skill skill : SkillRegistry.getSkillsByCategory(data.getCurrentAbility())) {
                    sb.append("\n").append(Component.translatable(skill.getTranslationKey()).getString())
                            .append(": ").append(data.hasLearnedSkill(skill.getId())
                            ? String.format("%.1f%%", data.getProficiency(skill.getId()) * 100)
                            : Component.translatable("gui.academy.debug.not_learned").getString());
                }
            }
            setText("main/panel_config/zone_elementlist", sb.toString());
        } else {
            setText("main/panel_config/zone_elementlist", status + "\n"
                    + Component.translatable("gui.academy.record.level").getString() + ": " + data.getPlayerLevel() + "\n"
                    + Component.translatable("gui.academy.record.cp").getString() + ": "
                    + String.format("%.0f/%.0f", data.getCurrentCp(), data.getMaxCp()) + "\n"
                    + Component.translatable("gui.academy.record.overload").getString() + ": "
                    + String.format("%.0f/%.0f", data.getCurrentOverload(), data.getMaxOverload()) + "\n"
                    + Component.translatable("gui.academy.debug.dev_state").getString() + ": "
                    + (data.getDevelopProgress() == null ? "IDLE" : data.getDevelopProgress().state));
        }
        setText("main/ui_info", Component.translatable("gui.academy.debug.page_hint").getString());
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_D) {
            showSkills = !showSkills;
            updateContent();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
