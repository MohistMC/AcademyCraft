package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.CGuiRenderUtils;
import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.DrawTexture;
import cn.lambdalib2.cgui.component.TextBox;
import com.mohistmc.academy.client.sound.ClientSoundUtils;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.terminal.AppRegistry;
import com.mohistmc.academy.terminal.TerminalApp;
import com.mohistmc.academy.world.AcademySounds;
import com.mohistmc.academy.world.block.DevMachineType;
import com.mohistmc.academy.world.item.DeveloperPortable;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Data Terminal driven by guis/terminal.xml (1.12.2 CGUI framework). */
@OnlyIn(Dist.CLIENT)
public class DataTerminalGui extends AcademyCGuiScreen {

    private static boolean routesBound = false;
    private int installedAppCount;

    private static final ResourceLocation APP_BACK_HIGHLIGHT = ResourceLocation.fromNamespaceAndPath(
            "academy", "textures/guis/data_terminal/app_back_highlight.png");
    private static final ResourceLocation CURSOR = ResourceLocation.fromNamespaceAndPath(
            "academy", "textures/guis/data_terminal/cursor.png");

    public DataTerminalGui() {
        super(Component.translatable("gui.academy.data_terminal"));
        this.floating3D = true;
        this.rightSideAnchor = true;
    }

    @Override
    protected void initGui() {
        bindBuiltinRoutes();
        loadGui("guis/terminal.xml");
        Widget back = widget("back");
        Widget template = widget("back/app_template");
        if (back == null || template == null) return;
        template.transform().doesDraw = false;

        Minecraft mc = Minecraft.getInstance();
        PlayerAbilityData data = mc.player == null ? null
                : mc.player.getData(AcademyAttachments.PLAYER_ABILITY);
        setText("back/text_static_0", "DATA");
        setText("back/text_static_1", "TERMINAL");
        if (data != null) {
            setText("back/text_username", mc.player.getName().getString());
        }
        Widget loading = widget("back/icon_loading");
        if (loading != null) loading.transform().doesDraw = false;
        Widget loadingText = widget("back/text_loading");
        if (loadingText != null) loadingText.transform().doesDraw = false;

        List<TerminalApp> apps = AppRegistry.getAllApps();
        int slot = 0;
        for (TerminalApp app : apps) {
            if (data != null && !data.hasApp(app.getAppId())) continue;
            int col = slot % 3;
            int row = slot / 3;
            slot++;
            Widget card = template.copy();
            card.name = "app_" + app.getAppId();
            card.transform().doesDraw = true;
            // 1.12.2 TerminalUI.updatePosition: START_X=65, START_Y=155, STEP=180.
            card.transform().x = 65 + col * 180;
            card.transform().y = 155 + row * 180;
            DrawTexture hl = new DrawTexture();
            hl.setTexture(APP_BACK_HIGHLIGHT);
            hl.zLevel = 1.0;
            hl.enabled = false;
            card.addComponent(hl);
            Widget icon = card.child("icon");
            if (icon != null) {
                DrawTexture dt = icon.getComponent(DrawTexture.class);
                if (dt != null) dt.setTexture(app.getIcon());
            }
            Widget text = card.child("text");
            if (text != null) {
                TextBox box = text.getComponent(TextBox.class);
                if (box != null) box.setContent(Component.translatable(app.getNameKey()).getString());
            }
            card.listenClick(() -> {
                ClientSoundUtils.playClient(AcademySounds.TERMINAL_CONFIRM, SoundSource.MASTER, 0.5f, 1.0f);
                app.open(Minecraft.getInstance());
            });
            back.addWidget(card);
        }
        installedAppCount = slot;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        Widget back = widget("back");
        if (back != null) {
            for (Widget card : back.children.values()) {
                if (!card.name.startsWith("app_")) continue;
                for (var comp : card.components) {
                    if (comp instanceof DrawTexture dt && dt.texture == APP_BACK_HIGHLIGHT) {
                        dt.enabled = card.hovered;
                    }
                }
            }
        }
        double pulse = 24 + Math.sin(System.currentTimeMillis() / 300.0) * 3;
        CGuiRenderUtils.blitTranslucent(graphics, CURSOR,
                mouseX - (int) (pulse / 2), mouseY - (int) (pulse / 2), (int) pulse, (int) pulse);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        long dayTime = mc.level == null ? 0 : mc.level.getDayTime() % 24000;
        int hour = (int) (dayTime / 1000);
        int minutes = (int) ((dayTime % 1000) * 60 / 1000);
        String timeText = String.format("%02d:%02d", hour, minutes);
        setText("back/text_appcount", Component.translatable("gui.academy.terminal.appcount",
                installedAppCount).getString() + ", " + timeText);
        setText("back/text_username", mc.player.getName().getString());
    }

    private static void bindBuiltinRoutes() {
        if (routesBound) return;
        routesBound = true;
        AppRegistry.bindOpenAction(AppRegistry.SKILL_TREE, mc -> {
            int energy = 0;
            if (mc.player != null && mc.player.getMainHandItem().getItem() instanceof DeveloperPortable portable) {
                energy = portable.getEnergyStored(mc.player.getMainHandItem());
            }
            mc.setScreen(new SkillTreeGui(true, false, DevMachineType.PORTABLE,
                    energy, DeveloperPortable.MAX_ENERGY, null));
        });
        AppRegistry.bindOpenAction(AppRegistry.SETTINGS, mc -> mc.setScreen(new SettingsAppGui()));
        AppRegistry.bindOpenAction(AppRegistry.TUTORIAL, mc -> mc.setScreen(new TutorialAppGui(true)));
        AppRegistry.bindOpenAction(AppRegistry.MEDIA_PLAYER, mc -> mc.setScreen(new MediaPlayerAppGui()));
        AppRegistry.bindOpenAction(AppRegistry.FREQ_TRANSMITTER, mc -> mc.setScreen(new FreqTransmitterGui()));
        AppRegistry.bindOpenAction(AppRegistry.ABOUT, mc -> mc.setScreen(
                new TextResourceGui(Component.translatable("item.academy.app_about"), "texts/about_credits.txt")));
        AppRegistry.bindOpenAction(AppRegistry.KNOWLEDGE_RECORD, mc -> mc.setScreen(new LifeRecordGui()));
        AppRegistry.bindOpenAction(AppRegistry.DEBUG_CONSOLE, mc -> mc.setScreen(new DebugConsoleGui()));
    }
}
