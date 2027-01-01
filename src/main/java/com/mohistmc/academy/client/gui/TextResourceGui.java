package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.TextBox;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.ui.layout.AboutLayout;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Scrollable text viewer driven by guis/about.xml (1.12.2 CGUI framework). */
@OnlyIn(Dist.CLIENT)
public class TextResourceGui extends AcademyCGuiScreen {

    private final AboutLayout layout = new AboutLayout();
    private final String resourcePath;
    private final List<String> lines = new ArrayList<>();
    private int scroll = 0;

    public TextResourceGui(Component title, String resourcePath) {
        super(title);
        this.resourcePath = resourcePath;
    }

    @Override
    protected void initGui() {
        installLayout(layout);
        lines.clear();
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, resourcePath);
        var resOpt = Minecraft.getInstance().getResourceManager().getResource(id);
        if (resOpt.isEmpty()) {
            lines.add("Missing resource: " + resourcePath);
        } else {
            try (InputStream in = resOpt.get().open();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String ln;
                while ((ln = reader.readLine()) != null) lines.add(ln);
            } catch (IOException e) {
                lines.add("Failed to load: " + resourcePath);
            }
        }
        rebuildLines();
    }

    private void rebuildLines() {
        Widget area = layout.mainAreaScrollArea.widget();
        if (area == null) return;
        area.clearWidgets();
        for (int i = 0; i < Math.min(lines.size(), 24); i++) {
            String text = lines.get(Math.min(lines.size() - 1, scroll + i));
            Widget line = new Widget("line_" + i);
            line.transform().x = 0;
            line.transform().y = i * 14;
            line.transform().width = 300;
            line.transform().height = 13;
            TextBox box = new TextBox();
            box.fontSize = 9;
            box.color = text.startsWith("==") ? 0xFF00E5FF : 0xFFFFFFFF;
            box.setContent(text.startsWith("==") ? text.replace("==", "").trim() : text);
            line.addComponent(box);
            area.addWidget(line);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        scroll = Math.max(0, Math.min(Math.max(0, lines.size() - 24), scroll - (int) Math.signum(deltaY) * 3));
        rebuildLines();
        return true;
    }
}
