package com.mohistmc.academy.client.ui.layout;

import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/rework/page_solar.xml */
@OnlyIn(Dist.CLIENT)
public final class PageSolarLayout implements UiLayout {

    public UiRef.WidgetRef main;
    public UiRef.TextureRef mainTexture;
    public UiRef.WidgetRef mainUiInv;
    public UiRef.TextureRef mainUiInvTexture;
    public UiRef.WidgetRef mainUiBlock;
    public UiRef.TextureRef mainUiBlockTexture;
    public UiRef.WidgetRef mainUiBlockAnimFrame;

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
                c2.widget("anim_frame", c23 -> {
                    mainUiBlockAnimFrame = c23.reference();
                    c23.size(104.0, 70.0).pos(56.0, 23.0).scale(0.6);
                });
            });
        });
    }
}
