package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.TextBox;
import com.mohistmc.academy.client.ui.layout.LifeRecordLayout;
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

    private final LifeRecordLayout layout = new LifeRecordLayout();

    public LifeRecordGui() {
        super(Component.translatable("gui.academy.record.title"));
    }

    @Override
    protected void initGui() {
        installLayout(layout);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        PlayerAbilityData data = mc.player.getData(AcademyAttachments.PLAYER_ABILITY);

        layout.tDiscoveredTitleText.content(data.hasAbility()
                ? Component.translatable(data.getCurrentAbility().getTranslationKey()).getString()
                : Component.translatable("gui.academy.record.none").getString());
        layout.tDiscoveredDescText.content(Component.translatable("gui.academy.record.level").getString()
                + ": " + data.getPlayerLevel() + "  |  "
                + Component.translatable("gui.academy.record.cp").getString() + ": "
                + String.format("%.0f/%.0f", data.getCurrentCp(), data.getMaxCp()));

        Widget back = layout.back.widget();
        Widget template = layout.tDiscovered.widget();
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
        layout.back.onClick(this::backToTerminal);
    }
}
