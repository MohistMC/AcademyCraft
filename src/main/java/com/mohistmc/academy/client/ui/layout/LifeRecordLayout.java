package com.mohistmc.academy.client.ui.layout;

import cn.lambdalib2.cgui.component.Transform;
import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiDefaults;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/life_record.xml */
@OnlyIn(Dist.CLIENT)
public final class LifeRecordLayout implements UiLayout {

    public UiRef.WidgetRef tTitleAcquired;
    public UiRef.TextureRef tTitleAcquiredTexture;
    public UiRef.WidgetRef tTitleDiscovered;
    public UiRef.TextureRef tTitleDiscoveredTexture;
    public UiRef.WidgetRef back;
    public UiRef.TextureRef backTexture;
    public UiRef.WidgetRef backScrollbar;
    public UiRef.TextureRef backScrollbarTexture;
    public UiRef.DragBarRef backScrollbarDragBar;
    public UiRef.TintRef backScrollbarTint;
    public UiRef.WidgetRef backArea;
    public UiRef.WidgetRef tDiscovered;
    public UiRef.TextureRef tDiscoveredTexture;
    public UiRef.WidgetRef tDiscoveredIcon;
    public UiRef.TextureRef tDiscoveredIconTexture;
    public UiRef.WidgetRef tDiscoveredTitle;
    public UiRef.TextBoxRef tDiscoveredTitleText;
    public UiRef.WidgetRef tDiscoveredDesc;
    public UiRef.TextBoxRef tDiscoveredDescText;

    @Override
    public void build(UiBuilder b) {
        b.widget("t_title_acquired", w -> {
            tTitleAcquired = w.reference();
            w.size(611.0, 44.0).pos(60.0, 290.0);
            tTitleAcquiredTexture = w.texture("academy:textures/guis/life_record/title_acquired.png");
        });
        b.widget("t_title_discovered", w -> {
            tTitleDiscovered = w.reference();
            w.size(611.0, 44.0).pos(60.0, 120.0);
            tTitleDiscoveredTexture = w.texture("academy:textures/guis/life_record/title_discovered.png");
        });
        b.widget("back", w -> {
            back = w.reference();
            w.size(742.0, 923.0).scale(0.2).center();
            backTexture = w.texture("academy:textures/guis/life_record/back.png");
            w.widget("scrollbar", c1 -> {
                backScrollbar = c1.reference();
                c1.size(9.0, 96.0).pos(671.0, 119.0);
                backScrollbarTexture = c1.texture("academy:textures/guis/life_record/rollbar.png");
                backScrollbarDragBar = c1.dragBar(119.0, 760.0);
                backScrollbarTint = c1.tint(UiDefaults.argb(0, 0, 0, 0), UiDefaults.argb(255, 255, 255, 80), false);
            });
            w.widget("area", c2 -> {
                backArea = c2.reference();
                c2.size(614.0, 740.0).pos(60.0, 120.0);
            });
        });
        b.widget("t_discovered", w -> {
            tDiscovered = w.reference();
            w.size(611.0, 107.0).pos(60.0, 165.0);
            tDiscoveredTexture = w.texture("academy:textures/guis/life_record/discovered_back.png");
            w.widget("icon", c1 -> {
                tDiscoveredIcon = c1.reference();
                c1.size(68.0, 68.0).pos(27.0, 0.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER).doesListenKey(false);
                tDiscoveredIconTexture = c1.texture("liutils:textures/cgui/missing.png");
            });
            w.widget("title", c2 -> {
                tDiscoveredTitle = c2.reference();
                c2.size(490.0, 45.0).pos(105.0, 15.0).doesListenKey(false);
                tDiscoveredTitleText = c2.text("Some VERY awesome Stuff");
                tDiscoveredTitleText.font("AC_Normal");
                tDiscoveredTitleText.emit(true);
            });
            w.widget("desc", c3 -> {
                tDiscoveredDesc = c3.reference();
                c3.size(490.0, 40.0).pos(105.0, 55.0).doesListenKey(false);
                tDiscoveredDescText = c3.text("The way to get the stuff");
                tDiscoveredDescText.font("AC_Normal");
                tDiscoveredDescText.emit(true);
            });
        });
    }
}
