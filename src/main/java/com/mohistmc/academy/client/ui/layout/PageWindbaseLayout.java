package com.mohistmc.academy.client.ui.layout;

import cn.lambdalib2.cgui.component.Transform;
import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/rework/page_windbase.xml */
@OnlyIn(Dist.CLIENT)
public final class PageWindbaseLayout implements UiLayout {

    public UiRef.WidgetRef main;
    public UiRef.TextureRef mainTexture;
    public UiRef.WidgetRef mainUiInv;
    public UiRef.TextureRef mainUiInvTexture;
    public UiRef.WidgetRef mainUiBlock;
    public UiRef.TextureRef mainUiBlockTexture;
    public UiRef.WidgetRef mainUiBlockIconBase;
    public UiRef.TextureRef mainUiBlockIconBaseTexture;
    public UiRef.WidgetRef mainUiBlockIconMiddle;
    public UiRef.TextureRef mainUiBlockIconMiddleTexture;
    public UiRef.WidgetRef mainUiBlockIconMain;
    public UiRef.TextureRef mainUiBlockIconMainTexture;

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
                mainUiBlockTexture = c2.texture("academy:textures/guis/ui/ui_windbase.png");
                c2.widget("icon_base", c23 -> {
                    mainUiBlockIconBase = c23.reference();
                    c23.size(24.0, 24.0).pos(0.0, 49.0).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                    mainUiBlockIconBaseTexture = c23.texture("academy:textures/guis/icons/icon_wind_base.png");
                });
                c2.widget("icon_middle", c24 -> {
                    mainUiBlockIconMiddle = c24.reference();
                    c24.size(24.0, 24.0).pos(0.0, 31.0).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                    mainUiBlockIconMiddleTexture = c24.texture("academy:textures/guis/icons/icon_wind_middle.png");
                });
                c2.widget("icon_main", c25 -> {
                    mainUiBlockIconMain = c25.reference();
                    c25.size(24.0, 24.0).pos(0.0, 13.0).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                    mainUiBlockIconMainTexture = c25.texture("academy:textures/guis/icons/icon_wind_main.png");
                });
            });
        });
    }
}
