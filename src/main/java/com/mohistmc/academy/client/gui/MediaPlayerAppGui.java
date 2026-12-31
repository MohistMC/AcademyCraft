package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.DrawTexture;
import cn.lambdalib2.cgui.component.ProgressBar;
import cn.lambdalib2.cgui.component.TextBox;
import com.mohistmc.academy.client.MediaPlayerManager;
import com.mohistmc.academy.terminal.MediaTrack;
import com.mohistmc.academy.terminal.MediaTrackRegistry;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.lwjgl.glfw.GLFW;

/** Media Player driven by guis/media_player.xml (1.12.2 CGUI framework). */
@OnlyIn(Dist.CLIENT)
public class MediaPlayerAppGui extends AcademyCGuiScreen {

    private static final int ROW_HEIGHT = 60;
    private int scroll = 0;

    public MediaPlayerAppGui() {
        super(Component.translatable("item.academy.app_media_player"));
    }

    @Override
    protected void initGui() {
        loadGui("guis/media_player.xml");
        Widget template = widget("back/t_one");
        Widget area = widget("back/area");
        if (template != null) template.transform().doesDraw = false;
        bind("back/stop", MediaPlayerManager::stop);
        bind("back/pop", this::playNext);
        List<MediaTrack> tracks = MediaTrackRegistry.getAllTracks();
        if (area != null && template != null) {
            int row = 0;
            for (MediaTrack track : tracks) {
                Widget copy = template.copy();
                copy.name = "track_" + row;
                copy.transform().x = 0;
                copy.transform().y = row * ROW_HEIGHT;
                copy.transform().doesDraw = true;
                Widget icon = copy.child("icon");
                if (icon != null) {
                    DrawTexture dt = icon.getComponent(DrawTexture.class);
                    if (dt != null) dt.setTexture(track.texture());
                }
                setChildText(copy, "title", Component.translatable(track.nameKey()).getString());
                setChildText(copy, "desc", Component.translatable(track.descKey()).getString());
                setChildText(copy, "time", MediaPlayerManager.formatTime(track.durationSeconds()));
                MediaTrack target = track;
                copy.listenClick(() -> MediaPlayerManager.play(target.trackId()));
                area.addWidget(copy);
                row++;
            }
        }
        updateRows();
        refresh();
    }

    private static void setChildText(Widget parent, String name, String text) {
        Widget child = parent.child(name);
        if (child == null) return;
        TextBox box = child.getComponent(TextBox.class);
        if (box != null) box.setContent(text);
    }

    private void playNext() {
        List<MediaTrack> tracks = MediaTrackRegistry.getAllTracks();
        if (tracks.isEmpty()) return;
        String current = MediaPlayerManager.getCurrentTrack();
        int idx = -1;
        for (int i = 0; i < tracks.size(); i++) {
            if (tracks.get(i).trackId().equals(current)) { idx = i; break; }
        }
        MediaPlayerManager.play(tracks.get((idx + 1) % tracks.size()).trackId());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        refresh();
    }

    private void refresh() {
        MediaTrack current = MediaTrackRegistry.getTrack(MediaPlayerManager.getCurrentTrack());
        String title = current == null
                ? Component.translatable("gui.academy.media.click_play").getString()
                : Component.translatable(current.nameKey()).getString();
        setText("back/title", title);
        setText("back/play_time", current == null ? "00:00"
                : MediaPlayerManager.formatTime(MediaPlayerManager.getElapsedSeconds())
                + " / " + MediaPlayerManager.formatTime(current.durationSeconds()));
        Widget bar = widget("back/progress");
        ProgressBar pb = bar == null ? null : bar.getComponent(ProgressBar.class);
        if (pb != null) pb.progress = MediaPlayerManager.getProgress();
    }

    private void updateRows() {
        Widget area = widget("back/area");
        if (area == null) return;
        int maxScroll = Math.max(0, area.children.size() - 4);
        scroll = Math.clamp(scroll, 0, maxScroll);
        int i = 0;
        for (Widget row : area.children.values()) {
            row.transform().y = (i - scroll) * ROW_HEIGHT;
            row.transform().doesDraw = i >= scroll && i < scroll + 4;
            i++;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int before = scroll;
        scroll += scrollY > 0 ? -1 : 1;
        updateRows();
        return scroll != before;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_H) {
            Minecraft.getInstance().setScreen(new TextResourceGui(
                    Component.translatable("item.academy.app_media_player"), "texts/media_readme.txt")
                    .returnToTerminalOnEsc());
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
