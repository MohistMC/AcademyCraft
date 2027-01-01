package com.mohistmc.academy.client.ui.layout;

import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiDefaults;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/terminal_installing.xml */
@OnlyIn(Dist.CLIENT)
public final class TerminalInstallingLayout implements UiLayout {

    public UiRef.WidgetRef main;
    public UiRef.TextureRef mainTexture;
    public UiRef.WidgetRef mainOutline;
    public UiRef.TextureRef mainOutlineTexture;
    public UiRef.WidgetRef mainCover;
    public UiRef.TextureRef mainCoverTexture;
    public UiRef.WidgetRef mainTag;
    public UiRef.TextureRef mainTagTexture;
    public UiRef.TextBoxRef mainTagText;
    public UiRef.WidgetRef mainProgbar;
    public UiRef.ProgressRef mainProgbarProgress;

    @Override
    public void build(UiBuilder b) {
        b.widget("main", w -> {
            main = w.reference();
            w.size(150.0, 9.0).pos(164.0, 203.0);
            mainTexture = w.texture("minecraft:<null>");
            mainTexture.color(UiDefaults.argb(60, 60, 60, 120));
            w.widget("outline", c1 -> {
                mainOutline = c1.reference();
                c1.size(147.0, 6.0).center();
                mainOutlineTexture = c1.texture("minecraft:<null>");
                mainOutlineTexture.color(UiDefaults.argb(255, 255, 255, 150));
            });
            w.widget("cover", c2 -> {
                mainCover = c2.reference();
                c2.size(146.0, 5.0).center();
                mainCoverTexture = c2.texture("minecraft:<null>");
                mainCoverTexture.color(UiDefaults.argb(30, 30, 30, 200));
            });
            w.widget("tag", c3 -> {
                mainTag = c3.reference();
                c3.size(40.0, 8.0).pos(0.0, -8.0);
                mainTagTexture = c3.texture("minecraft:<null>");
                mainTagTexture.color(UiDefaults.argb(60, 60, 60, 120));
                mainTagText = c3.localized("ac.gui.terminal.installing");
                mainTagText.font("AC_Normal");
                mainTagText.emit(true);
            });
            w.widget("progbar", c4 -> {
                mainProgbar = c4.reference();
                c4.size(145.0, 4.0).center();
                mainProgbarProgress = c4.progress(0.0);
                mainProgbarProgress.color(UiDefaults.argb(255, 255, 255, 200));
            });
        });
    }
}
