package com.mohistmc.academy.client.ui.layout;

import cn.lambdalib2.cgui.component.Transform;
import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiDefaults;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/about.xml */
@OnlyIn(Dist.CLIENT)
public final class AboutLayout implements UiLayout {

    public UiRef.WidgetRef main;
    public UiRef.TextureRef mainTexture;
    public UiRef.WidgetRef mainArea;
    public UiRef.WidgetRef mainAreaBtnCredits;
    public UiRef.TextureRef mainAreaBtnCreditsTexture;
    public UiRef.TintRef mainAreaBtnCreditsTint;
    public UiRef.WidgetRef mainAreaBtnCreditsGlow;
    public UiRef.TextureRef mainAreaBtnCreditsGlowTexture;
    public UiRef.WidgetRef mainAreaBtnCreditsText;
    public UiRef.TextBoxRef mainAreaBtnCreditsTextText;
    public UiRef.WidgetRef mainAreaBtnDonate;
    public UiRef.TextureRef mainAreaBtnDonateTexture;
    public UiRef.TintRef mainAreaBtnDonateTint;
    public UiRef.WidgetRef mainAreaBtnDonateGlow;
    public UiRef.TextureRef mainAreaBtnDonateGlowTexture;
    public UiRef.WidgetRef mainAreaBtnDonateText;
    public UiRef.TextBoxRef mainAreaBtnDonateTextText;
    public UiRef.WidgetRef mainAreaDragBar;
    public UiRef.TextureRef mainAreaDragBarTexture;
    public UiRef.TintRef mainAreaDragBarTint;
    public UiRef.DragBarRef mainAreaDragBarDragBar;
    public UiRef.WidgetRef mainAreaScrollArea;
    public UiRef.TextureRef mainAreaScrollAreaTexture;

    @Override
    public void build(UiBuilder b) {
        b.widget("main", w -> {
            main = w.reference();
            w.size(742.0, 923.0).scale(0.25).center();
            mainTexture = w.texture("academy:textures/guis/about/bg.png");
            mainTexture.zLevel(5.0);
            w.widget("area", c1 -> {
                mainArea = c1.reference();
                c1.size(630.0, 605.0).pos(53.0, 266.0);
                c1.widget("btn_credits", c12 -> {
                    mainAreaBtnCredits = c12.reference();
                    c12.size(315.0, 58.0);
                    mainAreaBtnCreditsTexture = c12.noTexture();
                    mainAreaBtnCreditsTexture.color(UiDefaults.argb(255, 254, 254, 49));
                    mainAreaBtnCreditsTexture.writeDepth(false);
                    mainAreaBtnCreditsTint = c12.tint(UiDefaults.argb(255, 255, 255, 0), UiDefaults.argb(255, 255, 255, 51), false);
                    c12.widget("glow", c123 -> {
                        mainAreaBtnCreditsGlow = c123.reference();
                        c123.size(332.0, 80.0).center().doesListenKey(false);
                        mainAreaBtnCreditsGlowTexture = c123.texture("academy:textures/guis/about/button_glow.png");
                        mainAreaBtnCreditsGlowTexture.color(UiDefaults.argb(41, 132, 241, 255));
                        mainAreaBtnCreditsGlowTexture.writeDepth(false);
                    });
                    c12.widget("text", c124 -> {
                        mainAreaBtnCreditsText = c124.reference();
                        c124.size(315.0, 58.0).doesListenKey(false);
                        mainAreaBtnCreditsTextText = c124.text("Credits");
                        mainAreaBtnCreditsTextText.fontSize(42.0f);
                        mainAreaBtnCreditsTextText.align("CENTER", "CENTER");
                        mainAreaBtnCreditsTextText.emit(true);
                    });
                });
                c1.widget("btn_donate", c15 -> {
                    mainAreaBtnDonate = c15.reference();
                    c15.size(315.0, 58.0).pos(315.0, 0.0);
                    mainAreaBtnDonateTexture = c15.noTexture();
                    mainAreaBtnDonateTexture.color(UiDefaults.argb(255, 254, 254, 49));
                    mainAreaBtnDonateTexture.writeDepth(false);
                    mainAreaBtnDonateTint = c15.tint(UiDefaults.argb(255, 255, 255, 0), UiDefaults.argb(255, 255, 255, 51), false);
                    c15.widget("glow", c156 -> {
                        mainAreaBtnDonateGlow = c156.reference();
                        c156.size(332.0, 80.0).center().doesListenKey(false);
                        mainAreaBtnDonateGlowTexture = c156.texture("academy:textures/guis/about/button_glow.png");
                        mainAreaBtnDonateGlowTexture.color(UiDefaults.argb(231, 156, 255, 255));
                        mainAreaBtnDonateGlowTexture.writeDepth(false);
                    });
                    c15.widget("text", c157 -> {
                        mainAreaBtnDonateText = c157.reference();
                        c157.size(315.0, 58.0).doesListenKey(false);
                        mainAreaBtnDonateTextText = c157.text("Donate");
                        mainAreaBtnDonateTextText.fontSize(42.0f);
                        mainAreaBtnDonateTextText.align("CENTER", "CENTER");
                        mainAreaBtnDonateTextText.emit(true);
                    });
                });
                c1.widget("drag_bar", c18 -> {
                    mainAreaDragBar = c18.reference();
                    c18.size(10.0, 70.0).pos(0.0, 58.0).align(Transform.Align.RIGHT, Transform.VAlign.TOP);
                    mainAreaDragBarTexture = c18.noTexture();
                    mainAreaDragBarTexture.color(UiDefaults.argb(255, 255, 255, 133));
                    mainAreaDragBarTexture.writeDepth(false);
                    mainAreaDragBarTint = c18.tint(UiDefaults.argb(255, 255, 255, 133), UiDefaults.argb(255, 255, 255, 167), true);
                    mainAreaDragBarDragBar = c18.dragBar(58.0, 530.0, "Y");
                });
                c1.widget("scroll_area", c19 -> {
                    mainAreaScrollArea = c19.reference();
                    c19.size(620.0, 540.0).pos(0.0, 58.0);
                    mainAreaScrollAreaTexture = c19.noTexture();
                    mainAreaScrollAreaTexture.color(UiDefaults.argb(0, 0, 0, 21));
                    mainAreaScrollAreaTexture.zLevel(100.0);
                });
            });
        });
    }
}
