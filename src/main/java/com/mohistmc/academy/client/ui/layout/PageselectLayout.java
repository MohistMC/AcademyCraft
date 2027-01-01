package com.mohistmc.academy.client.ui.layout;

import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/rework/pageselect.xml */
@OnlyIn(Dist.CLIENT)
public final class PageselectLayout implements UiLayout {

    public UiRef.WidgetRef main;
    public UiRef.TextureRef mainTexture;

    @Override
    public void build(UiBuilder b) {
        b.widget("main", w -> {
            main = w.reference();
            w.size(24.0, 24.0).center();
            mainTexture = w.texture("academy:textures/guis/icons/icon_inv.png");
        });
    }
}
