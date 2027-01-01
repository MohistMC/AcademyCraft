package com.mohistmc.academy.client.ui.layout;

import cn.lambdalib2.cgui.component.Transform;
import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiDefaults;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/rework/page_imagfusor.xml */
@OnlyIn(Dist.CLIENT)
public final class PageImagfusorLayout implements UiLayout {

    public UiRef.WidgetRef main;
    public UiRef.TextureRef mainTexture;
    public UiRef.WidgetRef mainUiInv;
    public UiRef.TextureRef mainUiInvTexture;
    public UiRef.WidgetRef mainUiBlock;
    public UiRef.TextureRef mainUiBlockTexture;
    public UiRef.WidgetRef mainTextImagneeded;
    public UiRef.TextBoxRef mainTextImagneededText;
    public UiRef.WidgetRef mainProgress;
    public UiRef.ProgressRef mainProgressProgress;

    @Override
    public void build(UiBuilder b) {
        b.widget("main", w -> {
            main = w.reference();
            w.size(176.0, 187.0).center();
            mainTexture = w.texture("academy:textures/guis/parent/parent_background.png");
            w.widget("ui_inv", c1 -> {
                mainUiInv = c1.reference();
                c1.size(176.0, 187.0).center();
                mainUiInvTexture = c1.texture("academy:textures/guis/ui/ui_inventory.png");
            });
            w.widget("ui_block", c2 -> {
                mainUiBlock = c2.reference();
                c2.size(176.0, 187.0).center();
                mainUiBlockTexture = c2.texture("academy:textures/guis/ui/ui_imagfusor.png");
            });
            w.widget("text_imagneeded", c3 -> {
                mainTextImagneeded = c3.reference();
                c3.size(44.0, 12.0).pos(68.0, 12.0);
                mainTextImagneededText = c3.text("10000");
                mainTextImagneededText.fontSize(12.0f);
                mainTextImagneededText.align("CENTER", "CENTER");
                mainTextImagneededText.font("AC_Normal");
                mainTextImagneededText.color(UiDefaults.argb(255, 255, 255, 204));
                mainTextImagneededText.emit(true);
                mainTextImagneededText.offset(0.0f, 1.5f);
            });
            w.widget("progress", c4 -> {
                mainProgress = c4.reference();
                c4.size(60.96875, 15.0).pos(0.1875, 46.5).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                mainProgressProgress = c4.progress(0.03465157362553334);
                mainProgressProgress.color(UiDefaults.argb(255, 255, 255, 255));
            });
        });
    }
}
