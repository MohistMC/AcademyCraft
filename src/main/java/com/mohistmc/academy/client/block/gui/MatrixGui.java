package com.mohistmc.academy.client.block.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.DrawTexture;
import cn.lambdalib2.cgui.component.TextBox;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.gui.AcademyCGuiContainerScreen;
import com.mohistmc.academy.client.ui.layout.PageInvLayout;
import com.mohistmc.academy.client.gui.MachineInfoArea;
import com.mohistmc.academy.network.InitMatrixPacket;
import com.mohistmc.academy.network.MatrixConfigPacket;
import com.mohistmc.academy.world.block.entity.MatrixBlockEntity;
import com.mohistmc.academy.world.menu.MatrixMenu;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 1.12.2 GuiMatrix2: InventoryPage("matrix") + InfoArea capacity histogram,
 * owner/range/bandwidth and dynamic wireless init/info section.
 */
@OnlyIn(Dist.CLIENT)
public class MatrixGui extends AcademyCGuiContainerScreen<MatrixMenu> {
    private final PageInvLayout layout = new PageInvLayout();

    private static final ResourceLocation UI_MATRIX = ResourceLocation.fromNamespaceAndPath(
            AcademyCraft.MODID, "textures/guis/ui/ui_matrix.png");

    private MachineInfoArea infoArea;
    private boolean lastInitialized;
    private boolean lastOwner;

    public MatrixGui(MatrixMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    protected void initGui() {
        loadMachineGui(layout);
        Widget block = layout.mainUiBlock.widget();
        if (block != null) {
            DrawTexture dt = block.getComponent(DrawTexture.class);
            if (dt != null) dt.setTexture(UI_MATRIX);
        }
        infoArea = new MachineInfoArea(183, 5, List.of(
                MachineInfoArea.HistElement.of("gui.academy.common.hist.capacity", 0xFFFF6C00,
                        () -> {
                            MatrixBlockEntity matrix = matrix();
                            return matrix == null || matrix.getCapacity() <= 0
                                    ? 0 : getCachedLoad() / (double) matrix.getCapacity();
                        },
                        () -> {
                            MatrixBlockEntity matrix = matrix();
                            return matrix == null ? "0/0" : getCachedLoad() + "/" + matrix.getCapacity();
                        })),
                List.of("gui.academy.common.prop.owner",
                        "gui.academy.common.prop.range",
                        "gui.academy.common.prop.bandwidth"), true);
        mountInfoArea(infoArea);
        clearNodeCache();
        refresh();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        refresh();
    }

    private MatrixBlockEntity matrix() {
        return blockEntity() instanceof MatrixBlockEntity m ? m : null;
    }

    private void refresh() {
        MatrixBlockEntity matrix = matrix();
        if (matrix == null) return;
        boolean initialized = matrix.isInitialized();
        var player = Minecraft.getInstance().player;
        boolean owner = player != null && matrix.isOwner(player);

        infoArea.setProperty(0, matrix.getPlacerName() == null || matrix.getPlacerName().isEmpty()
                ? Component.translatable("gui.academy.common.none").getString()
                : matrix.getPlacerName());
        infoArea.setProperty(1, String.format("%.0f", matrix.getRange()));
        infoArea.setProperty(2, MachineInfoArea.formatRate(matrix.getBandwidth()));

        if (initialized != lastInitialized || owner != lastOwner) {
            lastInitialized = initialized;
            lastOwner = owner;
            rebuildWirelessSection(matrix, initialized, owner);
        } else if (initialized) {
            syncField("matrix_dyn_ssid_val", matrix.getSSID());
            syncField("matrix_dyn_pass_val", matrix.getPassword());
        }
    }

    private void syncField(String name, String value) {
        Widget w = infoArea.root.child(name);
        if (w == null || w.focused) return;
        TextBox box = w.getComponent(TextBox.class);
        if (box != null) box.setContent(value == null ? "" : value);
    }

    /** 1.12.2 GuiMatrix2.rebuildInfo: dynamic sepline + SSID/password + INIT. */
    private void rebuildWirelessSection(MatrixBlockEntity matrix, boolean initialized, boolean owner) {
        Widget root = infoArea.root;
        for (String key : List.copyOf(root.children.keySet())) {
            if (key.startsWith("matrix_dyn_")) root.removeWidget(key);
        }
        // Base InfoArea: histogram (elemY=72) + seplineInfo (y=75, elemY=83) + 3 props (83/91/99, elemY=107).
        int y = 110; // blank(3) before the wireless sepline
        if (initialized) {
            addSep(root, "matrix_dyn_sep_wireless", y, "gui.academy.common.sep.wireless_info");
            Widget ssid = addRow(root, "matrix_dyn_ssid", y + 8, "gui.academy.common.prop.ssid",
                    matrix.getSSID() == null ? "" : matrix.getSSID(), false, owner);
            Widget pass = addRow(root, "matrix_dyn_pass", y + 16, "gui.academy.common.prop.password",
                    matrix.getPassword() == null ? "" : matrix.getPassword(), true, owner);
            if (owner) {
                setSubmit(ssid, value -> {
                    if (menu.pos != null) PacketDistributor.sendToServer(new MatrixConfigPacket(
                            menu.pos, Optional.of(value.trim()), Optional.empty()));
                });
                setSubmit(pass, value -> {
                    if (menu.pos != null) PacketDistributor.sendToServer(new MatrixConfigPacket(
                            menu.pos, Optional.empty(), Optional.of(value)));
                });
            }
        } else if (owner) {
            addSep(root, "matrix_dyn_sep_init", y, "gui.academy.common.sep.wireless_init");
            Widget ssid = addRow(root, "matrix_dyn_ssid", y + 8, "gui.academy.common.prop.ssid", "", false, true);
            Widget pass = addRow(root, "matrix_dyn_pass", y + 16, "gui.academy.common.prop.password", "", true, true);
            addInitButton(root, y + 26, ssid, pass);
        } else {
            addSep(root, "matrix_dyn_sep_noinit", y, "gui.academy.common.sep.wireless_noinit");
        }
    }

    private static void addSep(Widget root, String name, int y, String key) {
        Widget sep = textRow(root, name, 3, y, 97, 8,
                Component.translatable(key).getString(), 0x99FFFFFF, 6, false, null);
    }

    private static Widget addRow(Widget root, String name, int y, String key, String value,
                                 boolean password, boolean editable) {
        textRow(root, name + "_key", 6, y, 40, 8,
                Component.translatable(key).getString(), 0xFFFFFFFF, 8, false, null);
        return textRow(root, name + "_val", 46, y, 40, 8, value, 0xFFFFFFFF, 8, editable,
                password ? "echo" : null);
    }

    private void addInitButton(Widget root, int y, Widget ssid, Widget pass) {
        Widget init = new Widget("matrix_dyn_init");
        init.transform().x = 25;
        init.transform().y = y;
        init.transform().width = 50;
        init.transform().height = 10;
        TextBox label = new TextBox();
        label.fontSize = 9;
        label.color = 0xFF2ECC71;
        label.setContent("INIT");
        init.addComponent(label);
        init.listenClick(() -> {
            if (menu.pos == null) return;
            TextBox ssidBox = ssid.getComponent(TextBox.class);
            TextBox passBox = pass.getComponent(TextBox.class);
            String ssidText = ssidBox == null ? "" : ssidBox.getContent();
            String passText = passBox == null ? "" : passBox.getContent();
            PacketDistributor.sendToServer(new InitMatrixPacket(menu.pos,
                    ssidText.isEmpty() ? "Unnamed" : ssidText, passText));
            lastInitialized = false;
            lastOwner = false;
        });
        root.addWidget(init);
    }

    private static void setSubmit(Widget valueWidget, Consumer<String> action) {
        if (valueWidget == null) return;
        TextBox box = valueWidget.getComponent(TextBox.class);
        if (box != null) box.onSubmit = () -> action.accept(box.getContent());
    }

    private static Widget textRow(Widget root, String name, double x, double y, double w, double h,
                                  String content, int color, float fontSize, boolean editable, String mode) {
        Widget widget = new Widget(name);
        widget.transform().x = x;
        widget.transform().y = y;
        widget.transform().width = w;
        widget.transform().height = h;
        TextBox box = new TextBox();
        box.fontSize = fontSize;
        box.color = color;
        box.setContent(content);
        box.allowEdit = editable;
        if ("echo".equals(mode)) box.doesEcho = true;
        widget.addComponent(box);
        root.addWidget(widget);
        return widget;
    }
}
