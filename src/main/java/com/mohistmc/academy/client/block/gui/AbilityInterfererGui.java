package com.mohistmc.academy.client.block.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.DrawTexture;
import cn.lambdalib2.cgui.component.TextBox;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.gui.AcademyCGuiContainerScreen;
import com.mohistmc.academy.client.ui.layout.PageInterfereLayout;
import com.mohistmc.academy.client.gui.MachineInfoArea;
import com.mohistmc.academy.network.InterfererConfigPacket;
import com.mohistmc.academy.world.block.entity.AbilityInterfererBlockEntity;
import com.mohistmc.academy.world.menu.AbilityInterfererMenu;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

/** 1.12.2 GuiAbilityInterferer: whitelist editor, switch/range controls + wireless + energy histogram. */
@OnlyIn(Dist.CLIENT)
public class AbilityInterfererGui extends AcademyCGuiContainerScreen<AbilityInterfererMenu> {

    private static final ResourceLocation BUTTON_ON = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "textures/guis/button/button_switch_on.png");
    private static final ResourceLocation BUTTON_OFF = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "textures/guis/button/button_switch_off.png");

    private final PageInterfereLayout layout = new PageInterfereLayout();
    private MachineInfoArea infoArea;
    private final List<String> whitelist = new ArrayList<>();
    private String selected = null;
    private int scroll = 0;
    private String lastWhitelistKey = "";

    public AbilityInterfererGui(AbilityInterfererMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    protected void initGui() {
        loadContainerPages(layout);
        AbilityInterfererBlockEntity be = interferer();
        if (be == null) return;

        Widget template = layout.mainPanelWhitelistZoneWhitelistElement.widget();
        if (template != null) template.transform().doesDraw = false;
        layout.mainPanelWhitelistBtnUp.onClick( () -> moveSelected(be, -1));
        layout.mainPanelWhitelistBtnDown.onClick( () -> moveSelected(be, 1));
        layout.mainPanelWhitelistBtnRemove.onClick( () -> {
            if (selected == null || selected.isEmpty()) return;
            Set<String> next = new LinkedHashSet<>(whitelist);
            next.remove(selected);
            selected = null;
            sendConfig(be.isEnabled(), be.getRange(), next);
            lastWhitelistKey = "";
        });
        layout.mainPanelWhitelistBtnAdd.onClick( () -> addInputBox());

        infoArea = new MachineInfoArea(183, 5, List.of(
                MachineInfoArea.HistElement.of("gui.academy.common.hist.energy", 0xFF25C4FF,
                        () -> {
                            AbilityInterfererBlockEntity i = interferer();
                            return i == null ? 0 : i.getEnergy() / (double) AbilityInterfererBlockEntity.MAX_ENERGY;
                        },
                        () -> MachineInfoArea.formatIF(interferer() == null ? 0 : interferer().getEnergy()))),
                List.of(), false);
        mountInfoArea(infoArea);
        refresh();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        refresh();
    }

    private AbilityInterfererBlockEntity interferer() {
        if (menu == null || menu.pos == null || menu.inv == null) return null;
        BlockEntity be = menu.inv.player.level().getBlockEntity(menu.pos);
        return be instanceof AbilityInterfererBlockEntity i ? i : null;
    }

    private void refresh() {
        AbilityInterfererBlockEntity be = interferer();
        if (be == null) return;

        // 1.12.2 GuiAbilityInterferer: switch texture + brightness (1.0 / 0.6).
        DrawTexture swTex = layout.mainPanelConfigElementSwitchElementBtnSwitchTexture.component();
        if (swTex != null) {
            swTex.setTexture(be.isEnabled() ? BUTTON_ON : BUTTON_OFF);
            int lum = be.isEnabled() ? 255 : 153;
            swTex.color = (swTex.color & 0xFF000000) | (lum << 16) | (lum << 8) | lum;
        }
        layout.mainPanelConfigElementSwitchElementNameText.content(
                Component.translatable("gui.academy.interferer.status",
                        Component.translatable(be.isEnabled()
                                ? "gui.academy.interferer.on" : "gui.academy.interferer.off").getString()).getString());
        layout.mainPanelConfigElementRangeElementTextRangeText.content(String.valueOf(be.getRange()));
        
        layout.mainPanelConfigElementSwitchElementBtnSwitch.onClick(
                () -> sendConfig(be.isEnabled(), be.getRange(), be.getWhitelist(), !be.isEnabled()));
        layout.mainPanelConfigElementRangeElementBtnLeft.onClick(
                () -> sendConfig(be.isEnabled(), Math.max(AbilityInterfererBlockEntity.MIN_RANGE,
                        be.getRange() - 10), be.getWhitelist()));
        layout.mainPanelConfigElementRangeElementBtnRight.onClick(
                () -> sendConfig(be.isEnabled(), Math.min(AbilityInterfererBlockEntity.MAX_RANGE,
                        be.getRange() + 10), be.getWhitelist()));

        String key = String.join("\u0000", be.getWhitelist()) + ":" + selected;
        if (key.equals(lastWhitelistKey)) return;
        lastWhitelistKey = key;
        whitelist.clear();
        whitelist.addAll(be.getWhitelist());
        rebuildList();
        layout.mainPanelWhitelistZoneWhitelistElementElementNameText.content(
                String.join(", ", whitelist));
    }

    private void rebuildList() {
        Widget zone = layout.mainPanelWhitelistZoneWhitelist.widget();
        Widget template = layout.mainPanelWhitelistZoneWhitelistElement.widget();
        if (zone == null || template == null) return;
        for (String key : List.copyOf(zone.children.keySet())) {
            if (key.startsWith("whitelist_row_")) zone.removeWidget(key);
        }
        for (int i = scroll; i < whitelist.size() && i < scroll + 5; i++) {
            String name = whitelist.get(i);
            Widget copy = template.copy();
            copy.name = "whitelist_row_" + i;
            copy.transform().x = 0;
            copy.transform().y = (i - scroll) * 16;
            copy.transform().doesDraw = true;
            DrawTexture dt = copy.getComponent(DrawTexture.class);
            if (dt != null) dt.color = (dt.color & 0xFF000000) | 0x00FFFFFF;
            Widget nameWidget = copy.child("element_name");
            TextBox box = nameWidget == null ? null : nameWidget.getComponent(TextBox.class);
            if (box != null) box.setContent(name);
            copy.listenClick(() -> {
                selected = name;
                lastWhitelistKey = "";
            });
            zone.addWidget(copy);
        }
    }

    /** Moves the selected whitelist entry up/down; scrolls the list when nothing is selected. */
    private void moveSelected(AbilityInterfererBlockEntity be, int dir) {
        if (selected == null) {
            if (dir < 0) scroll = Math.max(0, scroll - 1);
            else scroll = Math.min(Math.max(0, whitelist.size() - 5), scroll + 1);
            lastWhitelistKey = "";
            return;
        }
        List<String> ordered = new ArrayList<>(whitelist);
        int idx = ordered.indexOf(selected);
        int target = idx + dir;
        if (idx < 0 || target < 0 || target >= ordered.size()) return;
        ordered.remove(idx);
        ordered.add(target, selected);
        sendConfig(be.isEnabled(), be.getRange(), new LinkedHashSet<>(ordered));
        lastWhitelistKey = "";
    }

    private void addInputBox() {
        Widget panel = layout.mainPanelWhitelist.widget();
        if (panel == null) return;
        Widget old = panel.child("whitelist_add_box");
        if (old != null) panel.removeWidget("whitelist_add_box");
        Widget boxWidget = new Widget("whitelist_add_box");
        boxWidget.transform().x = 50;
        boxWidget.transform().y = 5;
        boxWidget.transform().width = 40;
        boxWidget.transform().height = 10;
        TextBox box = new TextBox();
        box.fontSize = 8;
        box.color = 0xFFFFFFFF;
        box.allowEdit = true;
        box.maxLength = 24;
        box.onSubmit = () -> {
            String name = box.getContent().trim();
            if (!name.isEmpty()) {
                AbilityInterfererBlockEntity be = interferer();
                if (be != null) {
                    Set<String> next = new LinkedHashSet<>(be.getWhitelist());
                    next.add(name);
                    sendConfig(be.isEnabled(), be.getRange(), next);
                }
            }
            panel.removeWidget("whitelist_add_box");
            lastWhitelistKey = "";
        };
        boxWidget.addComponent(box);
        panel.addWidget(boxWidget);
    }

    private void sendConfig(boolean enabled, double range, Set<String> wl) {
        sendConfig(enabled, range, wl, enabled);
    }

    private void sendConfig(boolean enabled, double range, Set<String> wl, boolean newEnabled) {
        if (menu.pos == null) return;
        PacketDistributor.sendToServer(new InterfererConfigPacket(menu.pos, newEnabled, range,
                String.join(",", new LinkedHashSet<>(wl))));
        lastWhitelistKey = "";
    }
}
