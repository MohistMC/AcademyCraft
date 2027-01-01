package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.DrawTexture;
import cn.lambdalib2.cgui.component.Transform;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.layout.PageInvLayout;
import com.mohistmc.academy.client.ui.layout.PageWirelessLayout;
import com.mohistmc.academy.client.ui.layout.PageselectLayout;
import com.mohistmc.academy.network.RequestNodesPacket;
import com.mohistmc.academy.world.menu.AcademyMenu;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

/** CGUI-driven machine screen with 1.12.2 ContainerUI pages, tabs and info area. */
@OnlyIn(Dist.CLIENT)
public abstract class AcademyCGuiContainerScreen<T extends AcademyMenu> extends AcademyCGuiScreen
        implements MenuAccess<T> {

    private static CompoundTag pendingNodeData = null;
    private static int pendingLoad = -1;

    private record TabEntry(Widget widget, int index) {}

    private Widget pageMachine;
    private Widget pageWireless;
    private int activePage = 0;
    private final List<TabEntry> tabs = new ArrayList<>();
    private MachineInfoArea infoArea;
    private WirelessPageView wirelessView;
    private long lastLoadRequest = 0;

    protected final T menu;
    protected final Inventory playerInventory;

    protected AcademyCGuiContainerScreen(T menu, Inventory inv, Component title) {
        super(title);
        this.menu = menu;
        this.playerInventory = inv;
        bindMenu(menu);
    }

    @Override
    public T getMenu() {
        return menu;
    }

    protected BlockEntity blockEntity() {
        if (menu == null || menu.pos == null || menu.inv == null) return null;
        return menu.inv.player.level().getBlockEntity(menu.pos);
    }

    /** Builds the root "main" widget of a Java-declared layout, keeping its UiRef fields bound. */
    protected static Widget rootOf(UiLayout layout) {
        UiBuilder builder = new UiBuilder();
        layout.build(builder);
        return builder.build().children.get("main");
    }

    /** Loads one 176x187 ContainerUI page from a Java-declared layout. */
    protected void loadMachineGui(UiLayout machineLayout) {
        gui.clear();
        tabs.clear();
        infoArea = null;
        pageMachine = null;
        pageWireless = null;
        activePage = 0;
        Widget page = rootOf(machineLayout);
        if (page == null) return;
        ensureUiInv(page);
        placeTopLevel(page, 0, 0);
        gui.addWidget(page);
    }

    /** 1.12.2 ContainerUI: inventory + wireless pages with left-side tabs. */
    protected void loadContainerPages(UiLayout machineLayout) {
        PageWirelessLayout wirelessLayout = new PageWirelessLayout();
        rootOf(wirelessLayout); // binds every UiRef field before WirelessPageView uses them
        loadContainerUi(rootOf(machineLayout), wirelessLayout,
                rootOf(new PageselectLayout()), true);
    }

    /** Unified 1.12.2 TechUI.ContainerUI assembly (Java layouts). */
    protected void loadContainerUi(Widget machine, PageWirelessLayout wirelessLayout,
                                   Widget tabTemplate, boolean withWireless) {
        gui.clear();
        tabs.clear();
        infoArea = null;
        wirelessView = null;
        activePage = 0;
        menu.setSlotsActive(true);
        pageMachine = machine;
        pageWireless = withWireless && wirelessLayout != null ? wirelessLayout.main.widget() : null;
        if (pageMachine != null) {
            pageMachine.name = "machine_page";
            ensureUiInv(pageMachine);
            placeTopLevel(pageMachine, 0, 0);
            gui.addWidget(pageMachine);
        }
        if (pageWireless != null) {
            // 1.12.2 page_wireless.xml renders only parent_background.png; never inject ui_inv.
            pageWireless.name = "wireless_page";
            placeTopLevel(pageWireless, 0, 0);
            pageWireless.transform().doesDraw = false;
            gui.addWidget(pageWireless);
            wirelessView = new WirelessPageView(menu.pos, wirelessLayout);
            onWirelessPageReady(pageWireless);
        }
        if (tabTemplate != null) {
            tabTemplate.name = "tab";
            addTab(tabTemplate, "icon_inv", 0);
            if (withWireless) addTab(tabTemplate, "icon_wireless", 1);
        }
    }

    private void addTab(Widget template, String iconName, int index) {
        // 1.12.2 TechUI.TechUIWidget: icon_<page.id>, scale 0.7, pos(-20, idx * 22).
        Widget tab = template.copy();
        tab.name = "tab_" + iconName;
        setTabLayout(tab, -20, index * 22,
                "textures/guis/icons/" + iconName + ".png");
        tab.listenClick(() -> switchContainerPage(index));
        tabs.add(new TabEntry(tab, index));
        gui.addWidget(tab);
    }

    /** Mounts the right-side 1.12.2 InfoArea (driven by render()/tick()). */
    protected void mountInfoArea(MachineInfoArea area) {
        this.infoArea = area;
        if (area != null) gui.addWidget(area.root);
    }

    protected MachineInfoArea infoArea() {
        return infoArea;
    }

    /** Called after the wireless page is loaded, before tabs are created. */
    protected void onWirelessPageReady(Widget wireless) {}

    /** 1.12.2 WirelessPage icon_logo override (e.g. icon_tomatrix for node blocks). */
    protected void setWirelessLogo(ResourceLocation texture) {
        if (wirelessView != null) wirelessView.setLogo(texture);
    }

    protected void switchContainerPage(int page) {
        activePage = page;
        if (pageMachine != null) pageMachine.transform().doesDraw = page == 0;
        if (pageWireless != null) pageWireless.transform().doesDraw = page == 1;
        menu.setSlotsActive(page == 0);
        if (page == 1 && wirelessView != null) wirelessView.request();
        onContainerPageChanged(page);
    }

    protected int getContainerPage() { return activePage; }

    protected void onContainerPageChanged(int page) {}

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        // 1.12.2 TechUIWidget.FrameEvent: hover/current page brightens its tab.
        for (TabEntry tab : tabs) {
            DrawTexture dt = tab.widget().getComponent(DrawTexture.class);
            if (dt == null) continue;
            boolean current = tab.index() == activePage;
            int lum = current ? 255 : 204;   // Colors.f2i(1.0f) / f2i(0.8f)
            int alpha = (current || tab.widget().hovered) ? 255 : 204;
            dt.color = (alpha << 24) | (lum << 16) | (lum << 8) | lum;
        }
        if (infoArea != null) infoArea.tick();
        requestLoadIfNeeded();
        if (activePage == 1 && wirelessView != null) wirelessView.refresh();
    }

    private static void ensureUiInv(Widget page) {
        if (page.children.containsKey("ui_inv")) return;
        Widget invTemplate = rootOf(new PageInvLayout());
        Widget uiInv = invTemplate == null ? null : invTemplate.children.get("ui_inv");
        if (uiInv != null) {
            Map<String, Widget> ordered = new LinkedHashMap<>();
            ordered.put("ui_inv", uiInv);
            ordered.putAll(page.children);
            page.children.clear();
            page.children.putAll(ordered);
            uiInv.parent = page;
        }
    }

    private static void setTabLayout(Widget tab, int x, int y, String iconPath) {
        Transform t = tab.transform();
        t.x = x;
        t.y = y;
        t.scale = 0.7;
        t.alignWidth = Transform.Align.LEFT;
        t.alignHeight = Transform.VAlign.TOP;
        DrawTexture dt = tab.getComponent(DrawTexture.class);
        if (dt != null) dt.setTexture(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, iconPath));
    }

    private static void placeTopLevel(Widget w, int x, int y) {
        Transform t = w.transform();
        t.x = x;
        t.y = y;
        t.alignWidth = Transform.Align.LEFT;
        t.alignHeight = Transform.VAlign.TOP;
        t.scale = 1.0;
    }

    /** Cached node list pushed by NodeListSyncPacket (render-thread safe). */
    public static void receiveNodeList(CompoundTag data) {
        pendingNodeData = data;
        pendingLoad = data != null && data.contains("load") ? data.getInt("load") : -1;
    }

    public static void clearNodeCache() {
        pendingNodeData = null;
        pendingLoad = -1;
    }

    /** Server-authoritative network/node load synced by NodeListSyncPacket. */
    public static int getCachedLoad() {
        return Math.max(0, pendingLoad);
    }

    /** Periodically refreshes authoritative load (1.12.2 GuiNode MSG_QUERY_LINK cadence). */
    protected void requestLoadIfNeeded() {
        if (menu == null || menu.pos == null) return;
        long now = System.currentTimeMillis();
        if (now - lastLoadRequest >= 1000) {
            lastLoadRequest = now;
            PacketDistributor.sendToServer(new RequestNodesPacket(menu.pos));
        }
    }

    public static List<NodeEntry> getCachedNodes() {
        List<NodeEntry> result = new ArrayList<>();
        if (pendingNodeData == null || !pendingNodeData.contains("nodes")) return result;
        ListTag list = pendingNodeData.getList("nodes", 10);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompound(i);
            BlockPos pos = tag.contains("pos") ? BlockPos.of(tag.getLong("pos")) : null;
            result.add(new NodeEntry(tag.getString("name"), tag.getBoolean("needAuth"), pos,
                    tag.contains("load") ? tag.getInt("load") : 0,
                    tag.contains("capacity") ? tag.getInt("capacity") : 0));
        }
        return result;
    }

    public static int getConnectedIndex() {
        if (pendingNodeData == null || !pendingNodeData.contains("connectedIndex")) return -1;
        return pendingNodeData.getInt("connectedIndex");
    }

    public record NodeEntry(String name, boolean needAuth, BlockPos pos, int load, int capacity) {}
}
