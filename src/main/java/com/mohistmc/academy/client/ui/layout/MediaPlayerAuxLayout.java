package com.mohistmc.academy.client.ui.layout;

import cn.lambdalib2.cgui.component.Transform;
import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiDefaults;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/media_player_aux.xml */
@OnlyIn(Dist.CLIENT)
public final class MediaPlayerAuxLayout implements UiLayout {

    public UiRef.WidgetRef base;
    public UiRef.WidgetRef baseProgress;
    public UiRef.ProgressRef baseProgressProgress;
    public UiRef.WidgetRef baseTitle;
    public UiRef.TextBoxRef baseTitleText;
    public UiRef.WidgetRef baseProgressBase;
    public UiRef.TextureRef baseProgressBaseTexture;
    public UiRef.WidgetRef baseTime;
    public UiRef.TextBoxRef baseTimeText;

    @Override
    public void build(UiBuilder b) {
        b.widget("base", w -> {
            base = w.reference();
            w.size(145.0, 36.0).pos(-6.0, -6.0).align(Transform.Align.RIGHT, Transform.VAlign.BOTTOM);
            w.widget("progress", c1 -> {
                baseProgress = c1.reference();
                c1.size(120.0, 1.5).pos(14.0, 27.0);
                baseProgressProgress = c1.progress(0.5);
                baseProgressProgress.color(UiDefaults.argb(255, 255, 255, 204));
            });
            w.widget("title", c2 -> {
                baseTitle = c2.reference();
                c2.size(100.0, 10.0).pos(13.0, 17.0);
                baseTitleText = c2.text("Only My Railgun");
                baseTitleText.font("AC_Normal");
                baseTitleText.emit(true);
            });
            w.widget("progress_base", c3 -> {
                baseProgressBase = c3.reference();
                c3.size(120.0, 1.1).pos(14.0, 27.2);
                baseProgressBaseTexture = c3.texture("minecraft:<null>");
                baseProgressBaseTexture.color(UiDefaults.argb(0, 0, 0, 51));
            });
            w.widget("time", c4 -> {
                baseTime = c4.reference();
                c4.size(25.0, 10.0).pos(117.0, 27.0);
                baseTimeText = c4.text("04:30");
                baseTimeText.fontSize(8.5f);
                baseTimeText.font("AC_Normal");
                baseTimeText.emit(true);
            });
        });
    }
}
