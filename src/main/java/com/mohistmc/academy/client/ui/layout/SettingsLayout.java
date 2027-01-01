package com.mohistmc.academy.client.ui.layout;

import cn.lambdalib2.cgui.component.Transform;
import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiDefaults;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/settings.xml */
@OnlyIn(Dist.CLIENT)
public final class SettingsLayout implements UiLayout {

    public UiRef.WidgetRef tCheckbox;
    public UiRef.WidgetRef tCheckboxText;
    public UiRef.TextBoxRef tCheckboxTextText;
    public UiRef.WidgetRef tCheckboxBox;
    public UiRef.TextureRef tCheckboxBoxTexture;
    public UiRef.WidgetRef tCathead;
    public UiRef.WidgetRef tCatheadLine;
    public UiRef.TextureRef tCatheadLineTexture;
    public UiRef.WidgetRef tCatheadText;
    public UiRef.TextBoxRef tCatheadTextText;
    public UiRef.WidgetRef tKey;
    public UiRef.WidgetRef tKeyText;
    public UiRef.TextBoxRef tKeyTextText;
    public UiRef.WidgetRef tKeyKey;
    public UiRef.TextBoxRef tKeyKeyText;
    public UiRef.TintRef tKeyKeyTint;
    public UiRef.WidgetRef tCallback;
    public UiRef.WidgetRef tCallbackText;
    public UiRef.TextBoxRef tCallbackTextText;
    public UiRef.WidgetRef tCallbackButton;
    public UiRef.TintRef tCallbackButtonTint;
    public UiRef.TextBoxRef tCallbackButtonText;
    public UiRef.WidgetRef main;
    public UiRef.TextureRef mainTexture;
    public UiRef.WidgetRef mainScrollbar;
    public UiRef.TextureRef mainScrollbarTexture;
    public UiRef.DragBarRef mainScrollbarDragBar;
    public UiRef.TintRef mainScrollbarTint;
    public UiRef.WidgetRef mainArea;

    @Override
    public void build(UiBuilder b) {
        b.widget("t_checkbox", w -> {
            tCheckbox = w.reference();
            w.size(611.0, 60.0).pos(58.49999999999994, 280.0);
            w.widget("text", c1 -> {
                tCheckboxText = c1.reference();
                c1.size(300.0, 40.0).pos(15.0, 0.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER).doesListenKey(false);
                tCheckboxTextText = c1.localized("Hahaa");
                tCheckboxTextText.fontSize(40.0f);
                tCheckboxTextText.font("AC_Normal");
            });
            w.widget("box", c2 -> {
                tCheckboxBox = c2.reference();
                c2.size(35.0, 35.0).pos(550.0, 0.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                tCheckboxBoxTexture = c2.texture("liutils:textures/cgui/missing.png");
            });
        });
        b.widget("t_cathead", w -> {
            tCathead = w.reference();
            w.size(611.0, 60.0).pos(58.5, 200.0).doesListenKey(false);
            w.widget("line", c1 -> {
                tCatheadLine = c1.reference();
                c1.size(611.0, 4.0).align(Transform.Align.LEFT, Transform.VAlign.BOTTOM).doesListenKey(false);
                tCatheadLineTexture = c1.texture("minecraft:<null>");
                tCatheadLineTexture.color(UiDefaults.argb(255, 255, 255, 150));
            });
            w.widget("text", c2 -> {
                tCatheadText = c2.reference();
                c2.size(611.0, 60.0).pos(8.0, 0.0).doesListenKey(false);
                tCatheadTextText = c2.localized("niconioni~");
                tCatheadTextText.fontSize(42.0f);
                tCatheadTextText.font("AC_Normal");
                tCatheadTextText.color(UiDefaults.argb(255, 255, 255, 170));
            });
        });
        b.widget("t_key", w -> {
            tKey = w.reference();
            w.size(611.0, 60.0).pos(63.49999999999994, 305.0);
            w.widget("text", c1 -> {
                tKeyText = c1.reference();
                c1.size(300.0, 40.0).pos(15.0, 0.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                tKeyTextText = c1.localized("Hahaa");
                tKeyTextText.fontSize(40.0f);
                tKeyTextText.font("AC_Normal");
            });
            w.widget("key", c2 -> {
                tKeyKey = c2.reference();
                c2.size(160.0, 40.0).pos(440.0, 0.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                tKeyKeyText = c2.text("MOUSE1");
                tKeyKeyText.fontSize(40.0f);
                tKeyKeyText.font("AC_Normal");
                tKeyKeyTint = c2.tint(UiDefaults.argb(255, 255, 255, 0), UiDefaults.argb(255, 255, 255, 51), false);
            });
        });
        b.widget("t_callback", w -> {
            tCallback = w.reference();
            w.size(611.0, 60.0).pos(63.49999999999994, 390.0);
            w.widget("text", c1 -> {
                tCallbackText = c1.reference();
                c1.size(300.0, 40.0).pos(15.0, 0.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                tCallbackTextText = c1.localized("Hahaa");
                tCallbackTextText.fontSize(40.0f);
                tCallbackTextText.font("AC_Normal");
            });
            w.widget("button", c2 -> {
                tCallbackButton = c2.reference();
                c2.size(160.0, 40.0).pos(440.0, 0.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                tCallbackButtonTint = c2.tint(UiDefaults.argb(51, 51, 51, 255), UiDefaults.argb(85, 85, 85, 255), false);
                tCallbackButtonText = c2.text("OK");
                tCallbackButtonText.fontSize(40.0f);
                tCallbackButtonText.align("CENTER", "CENTER");
                tCallbackButtonText.font("AC_Normal");
                tCallbackButtonText.emit(true);
            });
        });
        b.widget("main", w -> {
            main = w.reference();
            w.size(742.0, 923.0).scale(0.2).center();
            mainTexture = w.texture("academy:textures/guis/settings.png");
            w.widget("scrollbar", c1 -> {
                mainScrollbar = c1.reference();
                c1.size(9.0, 96.0).pos(673.0, 119.0);
                mainScrollbarTexture = c1.texture("academy:textures/guis/life_record/rollbar.png");
                mainScrollbarDragBar = c1.dragBar(119.0, 760.0);
                mainScrollbarTint = c1.tint(UiDefaults.argb(0, 0, 0, 0), UiDefaults.argb(255, 255, 255, 80), false);
            });
            w.widget("area", c2 -> {
                mainArea = c2.reference();
                c2.size(614.0, 720.0).pos(60.0, 120.0).doesListenKey(false);
            });
        });
    }
}
