package cn.lambdalib2.auxgui;

import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 1.12.2 AuxGui equivalent for HUD overlays. */
@OnlyIn(Dist.CLIENT)
public abstract class AuxGui {

    public boolean visible = true;
    public boolean foreground = false;

    /** Called each HUD frame with absolute screen coordinates. */
    public abstract void draw(GuiGraphics graphics, int screenWidth, int screenHeight, float partialTick);
}
