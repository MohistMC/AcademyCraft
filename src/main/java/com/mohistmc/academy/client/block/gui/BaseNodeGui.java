package com.mohistmc.academy.client.block.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.CGUIComponent;
import cn.lambdalib2.cgui.component.DrawTexture;
import cn.lambdalib2.cgui.component.TextBox;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.gui.AcademyCGuiContainerScreen;
import com.mohistmc.academy.client.ui.layout.PageInvLayout;
import com.mohistmc.academy.client.gui.MachineInfoArea;
import com.mohistmc.academy.network.NodeConfigPacket;
import com.mohistmc.academy.world.block.entity.BaseNodeBlockEntity;
import com.mohistmc.academy.world.menu.BaseNodeMenu;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 1.12.2 GuiNode: InventoryPage("node") with effect_node animation + InfoArea
 * (energy/capacity, range/owner/node_name/password). The wireless matrix-network
 * page list is provided by AcademyCGuiContainerScreen.
 */
@OnlyIn(Dist.CLIENT)
public abstract class BaseNodeGui<T extends BaseNodeMenu> extends AcademyCGuiContainerScreen<T> {
    private final PageInvLayout layout = new PageInvLayout();

    private static final ResourceLocation UI_NODE =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/ui/ui_node.png");
    private static final ResourceLocation ICON_TO_MATRIX =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/icons/icon_tomatrix.png");
    private static final ResourceLocation EFFECT_NODE =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/guis/effect/effect_node.png");

    private MachineInfoArea infoArea;
    private long animLastChange = System.currentTimeMillis();
    private int animFrame = 0;
    private boolean animLinked;

    public BaseNodeGui(T menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    @Override
    protected void initGui() {
        loadContainerPages(layout);

        // InventoryPage("node"): page_inv.xml with ui_node.png background.
        Widget uiBlock = layout.mainUiBlock.widget();
        if (uiBlock != null) {
            DrawTexture dt = uiBlock.getComponent(DrawTexture.class);
            if (dt != null) dt.setTexture(UI_NODE);
        }
        // 1.12.2 GuiNode: animArea at (42, 35.5), size 186x75, scale 0.5,
        // 10-frame effect_node atlas (linked 8 frames/800ms, unlinked 2 frames/3000ms).
        Widget machinePage = layout.main.widget();
        if (machinePage != null) {
            Widget animArea = new Widget("node_anim");
            animArea.transform().x = 42;
            animArea.transform().y = 35.5;
            animArea.transform().width = 186;
            animArea.transform().height = 75;
            animArea.transform().scale = 0.5f;
            animArea.addComponent(new CGUIComponent() {
                @Override
                public void draw(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                    boolean linked = getConnectedIndex() >= 0;
                    if (linked != animLinked) {
                        animLinked = linked;
                        animFrame = 0;
                        animLastChange = System.currentTimeMillis();
                    }
                    int frames = linked ? 8 : 2;
                    long frameTime = linked ? 800 : 3000;
                    long now = System.currentTimeMillis();
                    if (now - animLastChange >= frameTime) {
                        animLastChange = now;
                        animFrame = (animFrame + 1) % frames;
                    }
                    int texFrame = (linked ? 0 : 8) + animFrame;
                    double time = now / 1000.0;
                    float breathe = (float) (0.675 + (1 + Math.sin(time / 0.8)) * 0.5 * 0.175);
                    RenderSystem.enableBlend();
                    RenderSystem.defaultBlendFunc();
                    graphics.setColor(1f, 1f, 1f, breathe);
                    graphics.blit(EFFECT_NODE, 0, 0, 186, 75, 0, texFrame * 75, 186, 75, 186, 750);
                    graphics.setColor(1f, 1f, 1f, 1f);
                }
            });
            machinePage.addWidget(animArea);
        }

        infoArea = new MachineInfoArea(183, 5, List.of(
                MachineInfoArea.HistElement.of("gui.academy.common.hist.energy", 0xFF25C4FF,
                        () -> {
                            BaseNodeBlockEntity node = node();
                            return node == null || node.getMaxEnergy() <= 0
                                    ? 0 : node.getEnergy() / node.getMaxEnergy();
                        },
                        () -> MachineInfoArea.formatIF(node() == null ? 0 : node().getEnergy())),
                MachineInfoArea.HistElement.of("gui.academy.common.hist.capacity", 0xFFFF6C00,
                        () -> {
                            BaseNodeBlockEntity node = node();
                            return node == null || node.getCapacity() <= 0
                                    ? 0 : getCachedLoad() / (double) node.getCapacity();
                        },
                        () -> {
                            BaseNodeBlockEntity node = node();
                            return getCachedLoad() + "/" + (node == null ? 0 : node.getCapacity());
                        })),
                List.of("gui.academy.common.prop.range",
                        "gui.academy.common.prop.owner",
                        "gui.academy.common.prop.node_name",
                        "gui.academy.common.prop.password"), true);
        mountInfoArea(infoArea);
        setupEditableProperties();
        clearNodeCache();
    }

    @Override
    protected void onWirelessPageReady(Widget wireless) {
        setWirelessLogo(ICON_TO_MATRIX);
    }

    private BaseNodeBlockEntity node() {
        return blockEntity() instanceof BaseNodeBlockEntity n ? n : null;
    }

    private void setupEditableProperties() {
        var player = Minecraft.getInstance().player;
        BaseNodeBlockEntity node = node();
        boolean owner = node != null && player != null && node.isOwner(player);
        Widget nameWidget = infoArea.root.child("val_gui.academy.common.prop.node_name");
        Widget passWidget = infoArea.root.child("val_gui.academy.common.prop.password");
        if (passWidget != null) {
            TextBox passBox = passWidget.getComponent(TextBox.class);
            if (passBox != null) passBox.doesEcho = true;
        }
        if (!owner) return;
        if (nameWidget != null) {
            TextBox box = nameWidget.getComponent(TextBox.class);
            if (box != null) {
                box.allowEdit = true;
                box.onSubmit = () -> {
                    if (menu.pos != null) {
                        PacketDistributor.sendToServer(new NodeConfigPacket(menu.pos,
                                Optional.of(box.getContent()), Optional.empty()));
                    }
                };
            }
        }
        if (passWidget != null) {
            TextBox box = passWidget.getComponent(TextBox.class);
            if (box != null) {
                box.allowEdit = true;
                box.onSubmit = () -> {
                    if (menu.pos != null) {
                        PacketDistributor.sendToServer(new NodeConfigPacket(menu.pos,
                                Optional.empty(), Optional.of(box.getContent())));
                    }
                };
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        BaseNodeBlockEntity node = node();
        if (node == null || infoArea == null) return;
        infoArea.setProperty(0, String.format("%.0f", node.getRange()));
        infoArea.setProperty(1, node.getPlacerName() == null || node.getPlacerName().isEmpty()
                ? Component.translatable("gui.academy.common.none").getString()
                : node.getPlacerName());
        Widget nameWidget = infoArea.root.child("val_gui.academy.common.prop.node_name");
        TextBox nameBox = nameWidget == null ? null : nameWidget.getComponent(TextBox.class);
        if (nameBox != null && !nameBox.allowEdit) nameBox.setContent(node.getNodeName());
        Widget passWidget = infoArea.root.child("val_gui.academy.common.prop.password");
        TextBox passBox = passWidget == null ? null : passWidget.getComponent(TextBox.class);
        if (passBox != null && !passBox.allowEdit) passBox.setContent(node.getPassword());
    }
}
