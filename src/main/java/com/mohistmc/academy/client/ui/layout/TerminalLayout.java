package com.mohistmc.academy.client.ui.layout;

import cn.lambdalib2.cgui.component.Transform;
import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiDefaults;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/terminal.xml */
@OnlyIn(Dist.CLIENT)
public final class TerminalLayout implements UiLayout {

    public UiRef.WidgetRef back;
    public UiRef.TextureRef backTexture;
    public UiRef.WidgetRef backTextAppcount;
    public UiRef.TextBoxRef backTextAppcountText;
    public UiRef.WidgetRef backIcon;
    public UiRef.TextureRef backIconTexture;
    public UiRef.WidgetRef backArrowUp;
    public UiRef.TextureRef backArrowUpTexture;
    public UiRef.WidgetRef backAppTemplate;
    public UiRef.TextureRef backAppTemplateTexture;
    public UiRef.WidgetRef backAppTemplateIcon;
    public UiRef.TextureRef backAppTemplateIconTexture;
    public UiRef.WidgetRef backAppTemplateText;
    public UiRef.TextBoxRef backAppTemplateTextText;
    public UiRef.WidgetRef backTextUsername;
    public UiRef.TextBoxRef backTextUsernameText;
    public UiRef.WidgetRef backIconLoading;
    public UiRef.TextureRef backIconLoadingTexture;
    public UiRef.WidgetRef backTextLoading;
    public UiRef.TextBoxRef backTextLoadingText;
    public UiRef.WidgetRef backTextStatic1;
    public UiRef.TextBoxRef backTextStatic1Text;
    public UiRef.WidgetRef backTextStatic0;
    public UiRef.TextBoxRef backTextStatic0Text;
    public UiRef.WidgetRef backArrowDown;
    public UiRef.TextureRef backArrowDownTexture;

    @Override
    public void build(UiBuilder b) {
        b.widget("back", w -> {
            back = w.reference();
            w.size(640.0, 785.0).doesListenKey(false);
            backTexture = w.texture("academy:textures/guis/data_terminal/back.png");
            w.widget("text_appcount", c1 -> {
                backTextAppcount = c1.reference();
                c1.size(300.0, 30.0).pos(-40.0, 84.0).align(Transform.Align.RIGHT, Transform.VAlign.TOP);
                backTextAppcountText = c1.text("9 Applications, 19:23");
                backTextAppcountText.fontSize(30.0f);
                backTextAppcountText.align("RIGHT", "CENTER");
                backTextAppcountText.font("AC_Normal");
                backTextAppcountText.color(UiDefaults.argb(255, 255, 255, 153));
                backTextAppcountText.emit(true);
            });
            w.widget("icon", c2 -> {
                backIcon = c2.reference();
                c2.size(50.0, 50.0).pos(40.0, 50.0);
                backIconTexture = c2.texture("academy:textures/guis/data_terminal/logo.png");
            });
            w.widget("arrow_up", c3 -> {
                backArrowUp = c3.reference();
                c3.size(100.0, 25.0).pos(0.0, 133.0).scale(0.8).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                backArrowUpTexture = c3.texture("academy:textures/guis/data_terminal/arrow_up.png");
            });
            w.widget("app_template", c4 -> {
                backAppTemplate = c4.reference();
                c4.size(151.0, 151.0).pos(30.0, 155.0).visible(false);
                backAppTemplateTexture = c4.texture("academy:textures/guis/data_terminal/app_back.png");
                c4.widget("icon", c45 -> {
                    backAppTemplateIcon = c45.reference();
                    c45.size(110.0, 110.0).pos(9.0, 32.0);
                    backAppTemplateIconTexture = c45.texture("academy:textures/guis/apps/knowledge_record/icon.png");
                    backAppTemplateIconTexture.color(UiDefaults.argb(255, 255, 255, 160));
                });
                c4.widget("text", c46 -> {
                    backAppTemplateText = c46.reference();
                    c46.size(151.0, 21.0).pos(0.0, 148.0);
                    backAppTemplateTextText = c46.text("Life Record");
                    backAppTemplateTextText.fontSize(32.0f);
                    backAppTemplateTextText.align("CENTER", "CENTER");
                    backAppTemplateTextText.font("AC_Normal");
                });
            });
            w.widget("text_username", c7 -> {
                backTextUsername = c7.reference();
                c7.size(200.0, 30.0).pos(-40.0, 41.66666666666667).align(Transform.Align.RIGHT, Transform.VAlign.TOP);
                backTextUsernameText = c7.text("[username]");
                backTextUsernameText.fontSize(40.0f);
                backTextUsernameText.align("RIGHT", "CENTER");
                backTextUsernameText.font("AC_Normal");
                backTextUsernameText.color(UiDefaults.argb(255, 255, 255, 204));
                backTextUsernameText.emit(true);
            });
            w.widget("icon_loading", c8 -> {
                backIconLoading = c8.reference();
                c8.size(48.0, 48.0).pos(25.0, -31.0);
                backIconLoadingTexture = c8.texture("academy:textures/guis/data_terminal/loading.png");
                backIconLoadingTexture.color(UiDefaults.argb(255, 255, 255, 190));
            });
            w.widget("text_loading", c9 -> {
                backTextLoading = c9.reference();
                c9.size(120.0, 30.0).pos(80.0, -23.0);
                backTextLoadingText = c9.text("Loading");
                backTextLoadingText.fontSize(30.0f);
                backTextLoadingText.font("AC_Normal");
                backTextLoadingText.color(UiDefaults.argb(255, 255, 255, 170));
                backTextLoadingText.emit(true);
            });
            w.widget("text_static_1", c10 -> {
                backTextStatic1 = c10.reference();
                c10.size(160.0, 30.0).pos(98.0, 74.0);
                backTextStatic1Text = c10.text("TERMINAL");
                backTextStatic1Text.fontSize(40.0f);
                backTextStatic1Text.font("AC_Normal");
                backTextStatic1Text.color(UiDefaults.argb(255, 255, 255, 170));
                backTextStatic1Text.emit(true);
            });
            w.widget("text_static_0", c11 -> {
                backTextStatic0 = c11.reference();
                c11.size(100.0, 30.0).pos(98.0, 42.0);
                backTextStatic0Text = c11.text("DATA");
                backTextStatic0Text.fontSize(40.0f);
                backTextStatic0Text.font("AC_Normal");
                backTextStatic0Text.color(UiDefaults.argb(255, 255, 255, 170));
                backTextStatic0Text.emit(true);
            });
            w.widget("arrow_down", c12 -> {
                backArrowDown = c12.reference();
                c12.size(100.0, 25.0).pos(0.0, -40.0).scale(0.8).align(Transform.Align.CENTER, Transform.VAlign.BOTTOM);
                backArrowDownTexture = c12.texture("academy:textures/guis/data_terminal/arrow_down.png");
            });
        });
    }
}
