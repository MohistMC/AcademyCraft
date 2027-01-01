package com.mohistmc.academy.client.ui.layout;

import cn.lambdalib2.cgui.component.Transform;
import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiDefaults;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/rework/page_metalformer.xml */
@OnlyIn(Dist.CLIENT)
public final class PageMetalformerLayout implements UiLayout {

    public UiRef.WidgetRef main;
    public UiRef.TextureRef mainTexture;
    public UiRef.WidgetRef mainUiInv;
    public UiRef.TextureRef mainUiInvTexture;
    public UiRef.WidgetRef mainUiBlock;
    public UiRef.TextureRef mainUiBlockTexture;
    public UiRef.WidgetRef mainProgress;
    public UiRef.ProgressRef mainProgressProgress;
    public UiRef.WidgetRef mainIconMode;
    public UiRef.TextureRef mainIconModeTexture;
    public UiRef.WidgetRef mainBtnLeft;
    public UiRef.TextureRef mainBtnLeftTexture;
    public UiRef.WidgetRef mainBtnRight;
    public UiRef.TextureRef mainBtnRightTexture;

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
                mainUiBlockTexture = c2.texture("academy:textures/guis/ui/ui_metalformer.png");
            });
            w.widget("progress", c3 -> {
                mainProgress = c3.reference();
                c3.size(57.0, 15.0).pos(0.0, 46.5).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                mainProgressProgress = c3.progress(0.0);
                mainProgressProgress.color(UiDefaults.argb(255, 255, 255, 255));
            });
            w.widget("icon_mode", c4 -> {
                mainIconMode = c4.reference();
                c4.size(24.0, 24.0).pos(0.0, 4.5).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                mainIconModeTexture = c4.texture("academy:textures/guis/icons/icon_former_refine.png");
            });
            w.widget("btn_left", c5 -> {
                mainBtnLeft = c5.reference();
                c5.size(16.0, 16.0).pos(-20.0, 8.5).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                mainBtnLeftTexture = c5.texture("academy:textures/guis/button/button_arrowlefta.png");
            });
            w.widget("btn_right", c6 -> {
                mainBtnRight = c6.reference();
                c6.size(16.0, 16.0).pos(20.0, 8.5).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                mainBtnRightTexture = c6.texture("academy:textures/guis/button/button_arrowrighta.png");
            });
        });
    }
}
