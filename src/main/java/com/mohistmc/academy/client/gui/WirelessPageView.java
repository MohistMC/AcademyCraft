package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.DrawTexture;
import cn.lambdalib2.cgui.component.TextBox;
import cn.lambdalib2.cgui.component.Tint;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.gui.AcademyCGuiContainerScreen.NodeEntry;
import com.mohistmc.academy.network.ConnectToNodePacket;
import com.mohistmc.academy.network.DisconnectFromNodePacket;
import com.mohistmc.academy.network.RequestNodesPacket;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 1.12.2 TechUI.WirelessPage: shared node/matrix list bound to a page_wireless.xml
 * widget tree. Used by both ContainerUI machine screens and the developer's
 * "Current Node" overlay.
 */
@OnlyIn(Dist.CLIENT)
public class WirelessPageView {

    private static final ResourceLocation ICON_CONNECTED =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/icons/icon_connected.png");
    private static final ResourceLocation ICON_UNCONNECTED =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/icons/icon_unconnected.png");
    private static final int VISIBLE_ROWS = 6;

    private final BlockPos machinePos;
    private final Widget root;
    private int scroll = 0;
    private int pendingAuthIndex = -1;
    private String lastSignature = "";

    public WirelessPageView(BlockPos machinePos, Widget root) {
        this.machinePos = machinePos;
        this.root = root;
        init();
    }

    public Widget root() {
        return root;
    }

    public void request() {
        if (machinePos != null) PacketDistributor.sendToServer(new RequestNodesPacket(machinePos));
    }

    public void setLogo(ResourceLocation texture) {
        Widget logo = root.child("icon_logo");
        DrawTexture dt = logo == null ? null : logo.getComponent(DrawTexture.class);
        if (dt != null) dt.setTexture(texture);
    }

    private void init() {
        Widget template = root.getWidget("panel_wireless/zone_elementlist/element");
        if (template != null) template.transform().doesDraw = false;
        bind("panel_wireless/btn_arrowup", () -> {
            scroll = Math.max(0, scroll - 1);
            lastSignature = "";
        });
        bind("panel_wireless/btn_arrowdown", () -> {
            int maxScroll = Math.max(0, AcademyCGuiContainerScreen.getCachedNodes().size() - VISIBLE_ROWS);
            scroll = Math.min(maxScroll, scroll + 1);
            lastSignature = "";
        });
        bind("panel_wireless/elem_connected/icon_connect", () -> {
            if (machinePos != null) PacketDistributor.sendToServer(new DisconnectFromNodePacket(machinePos));
        });
    }

    public void refresh() {
        List<NodeEntry> nodes = AcademyCGuiContainerScreen.getCachedNodes();
        int connected = AcademyCGuiContainerScreen.getConnectedIndex();
        String sig = nodes.size() + ":" + connected + ":" + scroll + ":" + pendingAuthIndex;
        if (sig.equals(lastSignature)) return;
        lastSignature = sig;

        Widget zone = root.getWidget("panel_wireless/zone_elementlist");
        Widget template = root.getWidget("panel_wireless/zone_elementlist/element");
        Widget connectedRow = root.getWidget("panel_wireless/elem_connected");
        if (zone == null || template == null) return;

        if (connectedRow != null) {
            boolean hasLink = connected >= 0 && connected < nodes.size();
            Widget icon = connectedRow.child("icon_connect");
            DrawTexture iconTex = icon == null ? null : icon.getComponent(DrawTexture.class);
            if (iconTex != null) {
                iconTex.setTexture(hasLink ? ICON_CONNECTED : ICON_UNCONNECTED);
                iconTex.color = hasLink ? 0xFFFFFFFF : 0x99FFFFFF;
            }
            if (icon != null) {
                Tint tint = icon.getComponent(Tint.class);
                if (tint != null) tint.enabled = hasLink;
            }
            Widget logo = connectedRow.child("icon_logo");
            DrawTexture logoTex = logo == null ? null : logo.getComponent(DrawTexture.class);
            if (logoTex != null) logoTex.color = hasLink ? 0xFFFFFFFF : 0x99FFFFFF;
            Widget name = connectedRow.child("text_name");
            TextBox nameBox = name == null ? null : name.getComponent(TextBox.class);
            if (nameBox != null) {
                nameBox.setContent(hasLink
                        ? nodes.get(connected).name()
                        : Component.translatable("gui.academy.common.pg_wireless.not_connected").getString());
            }
        }

        for (String key : List.copyOf(zone.children.keySet())) {
            if (key.startsWith("node_row_")) zone.removeWidget(key);
        }
        int row = 0;
        for (int i = scroll; i < nodes.size() && row < VISIBLE_ROWS; i++, row++) {
            if (i == connected) continue;
            NodeEntry node = nodes.get(i);
            Widget copy = template.copy();
            copy.name = "node_row_" + i;
            copy.transform().x = 0;
            copy.transform().y = row * 16;
            copy.transform().doesDraw = true;

            Widget name = copy.child("text_name");
            if (name != null) {
                TextBox box = name.getComponent(TextBox.class);
                if (box != null) box.setContent(node.name());
            }
            Widget key = copy.child("icon_key");
            if (key != null) key.transform().doesDraw = node.needAuth();

            Widget pass = copy.child("input_pass");
            if (pass != null) {
                pass.transform().doesDraw = pendingAuthIndex == i;
                TextBox passBox = pass.getComponent(TextBox.class);
                if (passBox != null) {
                    passBox.allowEdit = true;
                    passBox.doesEcho = true;
                    int targetIndex = i;
                    passBox.onSubmit = () -> {
                        List<NodeEntry> current = AcademyCGuiContainerScreen.getCachedNodes();
                        if (targetIndex < current.size() && machinePos != null
                                && current.get(targetIndex).pos() != null) {
                            PacketDistributor.sendToServer(new ConnectToNodePacket(
                                    machinePos, current.get(targetIndex).pos(), Optional.of(passBox.getContent())));
                        }
                        passBox.setContent("");
                        pendingAuthIndex = -1;
                        lastSignature = "";
                    };
                }
            }
            Widget conn = copy.child("icon_connect");
            if (conn != null) {
                int idx = i;
                conn.transform().doesDraw = !node.needAuth() || pendingAuthIndex == idx;
                conn.listenClick(() -> {
                    if (machinePos == null || node.pos() == null) return;
                    if (node.needAuth()) {
                        pendingAuthIndex = idx;
                        lastSignature = "";
                    } else {
                        PacketDistributor.sendToServer(new ConnectToNodePacket(
                                machinePos, node.pos(), Optional.empty()));
                    }
                });
            }
            zone.addWidget(copy);
        }
    }

    private void bind(String path, Runnable action) {
        Widget w = root.getWidget(path);
        if (w != null) w.listenClick(action);
    }
}
