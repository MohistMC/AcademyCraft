package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.CGui;
import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.Transform;
import cn.lambdalib2.cgui.loader.CGUIDocument;
import com.mohistmc.academy.AcademyCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * 1.12.2 SkillTree.button_wireless overlay: blackCover + centered
 * WirelessPage.userPage(tile) for the developer's "Current Node" button.
 */
@OnlyIn(Dist.CLIENT)
public class DevWirelessOverlay {

    private static final ResourceLocation PAGE_WIRELESS =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "guis/rework/page_wireless.xml");

    private final CGui gui = new CGui();
    private final Widget root;
    private final WirelessPageView view;
    private final Runnable onClose;
    private long lastRequest = 0;
    private double originX, originY;
    private float scale = 1.0f;

    public DevWirelessOverlay(BlockPos machinePos, Runnable onClose) {
        this.onClose = onClose;
        this.root = CGUIDocument.read(PAGE_WIRELESS).getWidget("main");
        this.root.name = "wireless_page";
        // 1.12.2 WirelessPage.window.centered(): center relative to the screen,
        // not to a zero-size origin. Anchor LEFT/TOP and apply the centered offset ourselves.
        Transform t = root.transform();
        t.x = 0;
        t.y = 0;
        t.alignWidth = Transform.Align.LEFT;
        t.alignHeight = Transform.VAlign.TOP;
        t.scale = 1.0f;
        gui.addWidget(root);
        this.view = new WirelessPageView(machinePos, root);
        AcademyCGuiContainerScreen.clearNodeCache();
        view.request();
        lastRequest = System.currentTimeMillis();
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, float devScale) {
        int screenW = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int screenH = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        graphics.fill(0, 0, screenW, screenH, 0x80000000);

        // page_wireless.xml main (176x187) and page_developer.xml main (400x187) share
        // height 187, so centering on screen matches 1.12.2's centered() overlay exactly.
        scale = devScale > 0 ? devScale : 1.0f;
        originX = (screenW - 176 * scale) / 2;
        originY = (screenH - 187 * scale) / 2;
        double lx = (mouseX - originX) / scale;
        double ly = (mouseY - originY) / scale;

        graphics.pose().pushPose();
        graphics.pose().translate(originX, originY, 0);
        graphics.pose().scale(scale, scale, 1.0f);
        gui.render(graphics, (int) lx, (int) ly, partialTick, 0, 0, 0, 0);
        graphics.pose().popPose();

        long now = System.currentTimeMillis();
        if (now - lastRequest >= 1000) {
            lastRequest = now;
            view.request();
        }
        view.refresh();
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double lx = (mouseX - originX) / scale;
        double ly = (mouseY - originY) / scale;
        Widget target = gui.hitTest(lx, ly, 0, 0, 0, 0);
        Widget clickable = null;
        for (Widget w = target; w != null; w = w.parent) {
            if (w.clickHandler != null) {
                clickable = w;
                break;
            }
        }
        if (button == 0 && clickable == null) {
            onClose.run(); // 1.12.2 Cover.LeftClickEvent closes the overlay
            return true;
        }
        return gui.mouseClicked(lx, ly, button, 0, 0, 0, 0);
    }

    public boolean keyPressed(int keyCode) {
        if (keyCode == 256) { // ESC
            onClose.run();
            return true;
        }
        return false;
    }
}
