package com.mohistmc.academy.client.ui.layout;

import cn.lambdalib2.cgui.component.Transform;
import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiDefaults;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/ui_edit.xml */
@OnlyIn(Dist.CLIENT)
public final class UiEditLayout implements UiLayout {

    public UiRef.WidgetRef main;
    public UiRef.TextureRef mainTexture;
    public UiRef.WidgetRef mainHeader;
    public UiRef.TextBoxRef mainHeaderText;
    public UiRef.WidgetRef mainBody;
    public UiRef.WidgetRef mainBodyTemplate;
    public UiRef.TintRef mainBodyTemplateTint;
    public UiRef.TextBoxRef mainBodyTemplateText;
    public UiRef.WidgetRef editbox;
    public UiRef.TextureRef editboxTexture;
    public UiRef.OutlineRef editboxOutline;
    public UiRef.WidgetRef editboxTextX;
    public UiRef.TextBoxRef editboxTextXText;
    public UiRef.WidgetRef editboxEditX;
    public UiRef.TextureRef editboxEditXTexture;
    public UiRef.TextBoxRef editboxEditXText;
    public UiRef.WidgetRef editboxTextY;
    public UiRef.TextBoxRef editboxTextYText;
    public UiRef.WidgetRef editboxEditY;
    public UiRef.TextureRef editboxEditYTexture;
    public UiRef.TextBoxRef editboxEditYText;

    @Override
    public void build(UiBuilder b) {
        b.widget("main", w -> {
            main = w.reference();
            w.size(144.0, 203.0).pos(94.0, 104.0).scale(0.5);
            mainTexture = w.texture("academy:textures/guis/window_ui_resize.png");
            w.widget("header", c1 -> {
                mainHeader = c1.reference();
                c1.size(128.0, 28.0).pos(0.0, 8.0).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                mainHeaderText = c1.localized("ac.gui.uiedit.elements");
                mainHeaderText.fontSize(18.0f);
                mainHeaderText.font("AC_Normal");
                mainHeaderText.color(UiDefaults.argb(255, 255, 255, 187));
                mainHeaderText.emit(true);
                mainHeaderText.offset(5.0f, 0.0f);
            });
            w.widget("body", c2 -> {
                mainBody = c2.reference();
                c2.size(128.0, 160.0).pos(0.0, 36.0).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                c2.widget("template", c23 -> {
                    mainBodyTemplate = c23.reference();
                    c23.size(128.0, 24.0).align(Transform.Align.CENTER, Transform.VAlign.TOP).visible(false);
                    mainBodyTemplateTint = c23.tint(UiDefaults.argb(255, 255, 255, 25), UiDefaults.argb(255, 255, 255, 127), false);
                    mainBodyTemplateText = c23.text("CP Indicator");
                    mainBodyTemplateText.fontSize(18.0f);
                    mainBodyTemplateText.font("AC_Normal");
                    mainBodyTemplateText.emit(true);
                    mainBodyTemplateText.offset(10.0f, 0.0f);
                });
            });
        });
        b.widget("editbox", w -> {
            editbox = w.reference();
            w.size(90.0, 16.0).pos(167.0, 121.0);
            editboxTexture = w.noTexture();
            editboxTexture.color(UiDefaults.argb(34, 34, 34, 187));
            editboxOutline = w.outline(2, UiDefaults.argb(255, 255, 255, 255));
            w.widget("text_x", c1 -> {
                editboxTextX = c1.reference();
                c1.size(10.0, 10.0).pos(2.0, 3.0);
                editboxTextXText = c1.text("X");
                editboxTextXText.font("AC_Normal");
                editboxTextXText.emit(true);
            });
            w.widget("edit_x", c2 -> {
                editboxEditX = c2.reference();
                c2.size(34.0, 10.0).pos(10.0, 3.0);
                editboxEditXTexture = c2.noTexture();
                editboxEditXTexture.color(UiDefaults.argb(51, 51, 51, 255));
                editboxEditXText = c2.text("");
                editboxEditXText.font("AC_Normal");
                editboxEditXText.editable(true);
                editboxEditXText.emit(true);
            });
            w.widget("text_y", c3 -> {
                editboxTextY = c3.reference();
                c3.size(10.0, 10.0).pos(46.0, 3.0);
                editboxTextYText = c3.text("Y");
                editboxTextYText.font("AC_Normal");
                editboxTextYText.emit(true);
            });
            w.widget("edit_y", c4 -> {
                editboxEditY = c4.reference();
                c4.size(34.0, 10.0).pos(53.0, 3.0);
                editboxEditYTexture = c4.noTexture();
                editboxEditYTexture.color(UiDefaults.argb(51, 51, 51, 255));
                editboxEditYText = c4.text("");
                editboxEditYText.font("AC_Normal");
                editboxEditYText.editable(true);
                editboxEditYText.emit(true);
            });
        });
    }
}
