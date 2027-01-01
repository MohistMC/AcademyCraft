package com.mohistmc.academy.client.ui.layout;

import cn.lambdalib2.cgui.component.Transform;
import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/preset_edit.xml */
@OnlyIn(Dist.CLIENT)
public final class PresetEditLayout implements UiLayout {

    public UiRef.WidgetRef template;
    public UiRef.TextureRef templateTexture;
    public UiRef.WidgetRef template3;
    public UiRef.TextureRef template3Texture;
    public UiRef.WidgetRef template3Icon;
    public UiRef.TextureRef template3IconTexture;
    public UiRef.WidgetRef template3Text;
    public UiRef.TextBoxRef template3TextText;
    public UiRef.WidgetRef templateTitle;
    public UiRef.TextBoxRef templateTitleText;
    public UiRef.WidgetRef template2;
    public UiRef.TextureRef template2Texture;
    public UiRef.WidgetRef template2Icon;
    public UiRef.TextureRef template2IconTexture;
    public UiRef.WidgetRef template2Text;
    public UiRef.TextBoxRef template2TextText;
    public UiRef.WidgetRef template1;
    public UiRef.TextureRef template1Texture;
    public UiRef.WidgetRef template1Icon;
    public UiRef.TextureRef template1IconTexture;
    public UiRef.WidgetRef template1Text;
    public UiRef.TextBoxRef template1TextText;
    public UiRef.WidgetRef template0;
    public UiRef.TextureRef template0Texture;
    public UiRef.WidgetRef template0Icon;
    public UiRef.TextureRef template0IconTexture;
    public UiRef.WidgetRef template0Text;
    public UiRef.TextBoxRef template0TextText;
    public UiRef.WidgetRef background;
    public UiRef.TextBoxRef backgroundText;

    @Override
    public void build(UiBuilder b) {
        b.widget("template", w -> {
            template = w.reference();
            w.size(116.25, 141.5).center();
            templateTexture = w.texture("academy:textures/guis/preset_settings/back.png");
            w.widget("3", c1 -> {
                template3 = c1.reference();
                c1.size(110.0, 34.75).pos(0.5, 105.75).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                template3Texture = c1.texture("academy:textures/guis/preset_settings/selected.png");
                c1.widget("icon", c12 -> {
                    template3Icon = c12.reference();
                    c12.size(26.5, 26.5).pos(2.25, 3.75).doesListenKey(false);
                    template3IconTexture = c12.texture("liutils:textures/cgui/missing.png");
                });
                c1.widget("text", c13 -> {
                    template3Text = c13.reference();
                    c13.size(62.5, 15.0).pos(36.25, 10.0).doesListenKey(false);
                    template3TextText = c13.text("Railgun");
                    template3TextText.font("AC_Normal");
                    template3TextText.emit(true);
                });
            });
            w.widget("title", c4 -> {
                templateTitle = c4.reference();
                c4.size(35.0, 15.0).pos(0.5, -15.0).align(Transform.Align.CENTER, Transform.VAlign.TOP).doesListenKey(false);
                templateTitleText = c4.text("Preset #1");
                templateTitleText.font("AC_Normal");
                templateTitleText.emit(true);
            });
            w.widget("2", c5 -> {
                template2 = c5.reference();
                c5.size(110.0, 34.75).pos(0.5, 71.0).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                template2Texture = c5.texture("academy:textures/guis/preset_settings/selected.png");
                c5.widget("icon", c56 -> {
                    template2Icon = c56.reference();
                    c56.size(26.5, 26.5).pos(2.25, 3.75).doesListenKey(false);
                    template2IconTexture = c56.texture("liutils:textures/cgui/missing.png");
                });
                c5.widget("text", c57 -> {
                    template2Text = c57.reference();
                    c57.size(62.5, 15.0).pos(36.25, 10.0).doesListenKey(false);
                    template2TextText = c57.text("Railgun");
                    template2TextText.font("AC_Normal");
                    template2TextText.emit(true);
                });
            });
            w.widget("1", c8 -> {
                template1 = c8.reference();
                c8.size(110.0, 34.75).pos(0.5, 36.25).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                template1Texture = c8.texture("academy:textures/guis/preset_settings/selected.png");
                c8.widget("icon", c89 -> {
                    template1Icon = c89.reference();
                    c89.size(26.5, 26.5).pos(2.25, 3.75).doesListenKey(false);
                    template1IconTexture = c89.texture("liutils:textures/cgui/missing.png");
                });
                c8.widget("text", c810 -> {
                    template1Text = c810.reference();
                    c810.size(62.5, 15.0).pos(36.25, 10.0).doesListenKey(false);
                    template1TextText = c810.text("Railgun");
                    template1TextText.font("AC_Normal");
                    template1TextText.emit(true);
                });
            });
            w.widget("0", c11 -> {
                template0 = c11.reference();
                c11.size(110.0, 34.75).pos(0.5, 1.5).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                template0Texture = c11.texture("academy:textures/guis/preset_settings/selected.png");
                c11.widget("icon", c1112 -> {
                    template0Icon = c1112.reference();
                    c1112.size(26.5, 26.5).pos(2.25, 3.75).doesListenKey(false);
                    template0IconTexture = c1112.texture("liutils:textures/cgui/missing.png");
                });
                c11.widget("text", c1113 -> {
                    template0Text = c1113.reference();
                    c1113.size(62.5, 15.0).pos(36.25, 10.0).doesListenKey(false);
                    template0TextText = c1113.text("Railgun");
                    template0TextText.font("AC_Normal");
                    template0TextText.emit(true);
                });
            });
        });
        b.widget("background", w -> {
            background = w.reference();
            w.size(80.0, 18.0).pos(5.0, 5.0).doesListenKey(false);
            backgroundText = w.localized("ac.gui.preset_edit.name");
            backgroundText.fontSize(12.0f);
            backgroundText.font("AC_Normal");
            backgroundText.emit(true);
        });
    }
}
