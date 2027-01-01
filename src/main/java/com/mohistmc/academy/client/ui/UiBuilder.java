package com.mohistmc.academy.client.ui;

import cn.lambdalib2.cgui.WidgetContainer;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Entry point for declaring a CGUI layout tree in Java. Single-use per screen init. */
@OnlyIn(Dist.CLIENT)
public final class UiBuilder {

    private final Map<String, UiRef<?>> paths = new LinkedHashMap<>();
    private final UiNode root = new UiNode("", "", paths);
    private boolean built;

    public UiRef.WidgetRef widget(String name, Consumer<UiNode> configure) {
        return root.widget(name, configure);
    }

    public UiRef<?> ref(String path) {
        return paths.get(path);
    }

    public Map<String, UiRef<?>> refs() {
        return Collections.unmodifiableMap(paths);
    }

    public WidgetContainer build() {
        if (built) throw new IllegalStateException("UiBuilder is single-use");
        built = true;
        WidgetContainer container = new WidgetContainer();
        for (UiNode child : root.children()) {
            container.addWidget(child.build());
        }
        return container;
    }
}
