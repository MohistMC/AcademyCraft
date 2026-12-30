package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.TextBox;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.Skill;
import com.mohistmc.academy.skill.SkillRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Life Record driven by guis/life_record.xml (1.12.2 CGUI framework). */
@OnlyIn(Dist.CLIENT)
public class LifeRecordGui extends AcademyCGuiScreen {

    public LifeRecordGui() {
        super(Component.translatable("gui.academy.record.title"));
    }

    @Override
    protected void initGui() {
        loadGui("guis/life_record.xml");
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        PlayerAbilityData data = mc.player.getData(AcademyAttachments.PLAYER_ABILITY);

        setText("t_title_acquired", Component.translatable("gui.academy.record.ability").getString());
        setText("t_title_discovered", Component.translatable("gui.academy.record.skills", data.getLearnedSkills().size()).getString());
        setText("t_discovered/title", data.hasAbility()
                ? Component.translatable(data.getCurrentAbility().getTranslationKey()).getString()
                : Component.translatable("gui.academy.record.none").getString());
        setText("t_discovered/desc", Component.translatable("gui.academy.record.level").getString()
                + ": " + data.getPlayerLevel() + "  |  "
                + Component.translatable("gui.academy.record.cp").getString() + ": "
                + String.format("%.0f/%.0f", data.getCurrentCp(), data.getMaxCp()));

        Widget back = widget("back");
        if (back == null) return;
        Widget template = widget("t_discovered");
        back.addWidget(template.copy());
        int i = 0;
        for (String id : data.getLearnedSkills()) {
            Skill skill = SkillRegistry.getSkill(id);
            String name = skill == null ? id : Component.translatable(skill.getTranslationKey()).getString();
            String prof = String.format("%.1f%%", data.getProficiency(id) * 100);
            Widget row = template.copy();
            row.name = "skill_" + i;
            row.transform().y = 60 + i * 40;
            TextBox title = row.child("title") == null ? null : row.child("title").getComponent(TextBox.class);
            TextBox desc = row.child("desc") == null ? null : row.child("desc").getComponent(TextBox.class);
            if (title != null) title.setContent(name);
            if (desc != null) desc.setContent(prof);
            back.addWidget(row);
            i++;
        }
        bind("back", this::backToTerminal);
    }
}
