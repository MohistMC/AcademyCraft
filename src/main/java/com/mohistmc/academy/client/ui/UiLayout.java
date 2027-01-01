package com.mohistmc.academy.client.ui;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Reusable declarative layout definition, equivalent to one 1.12.2 CGUI XML document. */
@OnlyIn(Dist.CLIENT)
@FunctionalInterface
public interface UiLayout {

    void build(UiBuilder builder);
}
