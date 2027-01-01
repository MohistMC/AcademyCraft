package com.mohistmc.academy.client.ui;

import cn.lambdalib2.cgui.WidgetContainer;
import com.mohistmc.academy.client.gui.AcademyCGuiScreen;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Base screen that installs a Java-declared layout into the CGUI widget tree. */
@OnlyIn(Dist.CLIENT)
public abstract class UiScreen extends AcademyCGuiScreen {

    protected UiScreen(Component title) {
        super(title);
    }

    protected final WidgetContainer install(UiLayout layout) {
        UiBuilder builder = new UiBuilder();
        layout.build(builder);
        return install(builder);
    }

    protected final WidgetContainer install(Consumer<UiBuilder> layout) {
        UiBuilder builder = new UiBuilder();
        layout.accept(builder);
        return install(builder);
    }

    private WidgetContainer install(UiBuilder builder) {
        WidgetContainer doc = builder.build();
        for (var widget : doc.children.values()) {
            gui.addWidget(widget);
        }
        return doc;
    }
}
