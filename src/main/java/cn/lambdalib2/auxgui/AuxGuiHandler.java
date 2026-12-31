package cn.lambdalib2.auxgui;

import com.mohistmc.academy.AcademyCraft;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/** Registry and render dispatcher for AuxGui overlays. */
@EventBusSubscriber(modid = AcademyCraft.MODID, value = Dist.CLIENT)
public final class AuxGuiHandler {

    private static final List<AuxGui> GUIS = new ArrayList<>();

    private AuxGuiHandler() {}

    public static void register(AuxGui gui) {
        if (gui != null && !GUIS.contains(gui)) GUIS.add(gui);
    }

    public static void unregister(AuxGui gui) {
        GUIS.remove(gui);
    }

    public static boolean isRegistered(AuxGui gui) {
        return GUIS.contains(gui);
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;
        GuiGraphics graphics = event.getGuiGraphics();
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        for (AuxGui gui : GUIS) {
            if (gui.visible) gui.draw(graphics, w, h, 0f);
        }
    }
}
