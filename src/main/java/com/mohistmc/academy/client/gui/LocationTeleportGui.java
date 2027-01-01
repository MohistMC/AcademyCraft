package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.TextBox;
import com.mohistmc.academy.client.ui.layout.LocteleNewLayout;
import com.mohistmc.academy.network.LocTeleportActionPacket;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.TeleportLocation;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

/** Location Teleport driven by guis/loctele_new.xml (1.12.2 CGUI framework). */
@OnlyIn(Dist.CLIENT)
public class LocationTeleportGui extends AcademyCGuiScreen {

    private final LocteleNewLayout layout = new LocteleNewLayout();
    private String inputName = "";
    private Widget inputWidget;

    public LocationTeleportGui() {
        super(Component.translatable("gui.academy.loctele.title"));
    }

    @Override
    protected void initGui() {
        installLayout(layout);
        Widget list = layout.rootMenuList.widget();
        Widget elemTemplate = layout.rootMenuListElemTemplate.widget();
        Widget addTemplate = layout.rootMenuListAddTemplate.widget();
        if (list == null || elemTemplate == null || addTemplate == null) return;
        elemTemplate.transform().doesDraw = false;
        addTemplate.transform().doesDraw = false;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        PlayerAbilityData data = mc.player.getData(AcademyAttachments.PLAYER_ABILITY);
        List<TeleportLocation> locations = data.getTeleportLocations();
        int y = 0;
        for (int i = 0; i < locations.size(); i++) {
            TeleportLocation loc = locations.get(i);
            int idx = i;
            Widget card = elemTemplate.copy();
            card.transform().doesDraw = true;
            card.transform().y = y;
            TextBox text = card.child("text") == null ? null : card.child("text").getComponent(TextBox.class);
            if (text != null) text.setContent(loc.name() + "  " + loc.dimension()
                    + String.format(" (%.0f, %.0f, %.0f)", loc.x(), loc.y(), loc.z()));
            Widget tp = card.child("btn_teleport");
            if (tp != null) tp.listenClick(() -> {
                PacketDistributor.sendToServer(new LocTeleportActionPacket(LocTeleportActionPacket.PERFORM, idx, ""));
                Minecraft.getInstance().setScreen(null);
            });
            Widget rm = card.child("btn_remove");
            if (rm != null) rm.listenClick(() ->
                    PacketDistributor.sendToServer(new LocTeleportActionPacket(LocTeleportActionPacket.REMOVE, idx, "")));
            list.addWidget(card);
            y += 34;
        }

        Widget add = addTemplate.copy();
        add.name = "add";
        add.transform().doesDraw = true;
        add.transform().y = y;
        Widget input = add.child("input_text");
        inputWidget = input;
        if (input != null) {
            TextBox box = input.getComponent(TextBox.class);
            if (box != null) {
                box.allowEdit = true;
                box.setContent(inputName);
                Widget focused = input;
                add.listenClick(() -> gui.focusedWidget = focused);
            }
        }
        Widget confirm = add.child("btn_confirm");
        if (confirm != null) confirm.listenClick(() -> {
            PacketDistributor.sendToServer(new LocTeleportActionPacket(LocTeleportActionPacket.ADD, -1, inputName));
            inputName = "";
            Minecraft.getInstance().setScreen(new LocationTeleportGui());
        });
        list.addWidget(add);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (gui.focusedWidget == inputWidget) {
            if (chr >= 32 && inputName.length() < 32) {
                inputName += chr;
                TextBox box = inputWidget.getComponent(TextBox.class);
                if (box != null) box.setContent(inputName);
                return true;
            }
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 259 && gui.focusedWidget == inputWidget && !inputName.isEmpty()) {
            inputName = inputName.substring(0, inputName.length() - 1);
            TextBox box = inputWidget.getComponent(TextBox.class);
            if (box != null) box.setContent(inputName);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
