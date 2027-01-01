package cn.lambdalib2.cgui.component;

import cn.lambdalib2.cgui.Widget;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Base class for CGUI components (1.12.2 API compatibility layer). */
@OnlyIn(Dist.CLIENT)
public abstract class CGUIComponent {

    public Widget widget;
    public boolean enabled = true;
    public double zLevel = 0;

    public CGUIComponent() {}

    public CGUIComponent(Widget widget) {
        this.widget = widget;
    }

    /** Draws this component in widget-local coordinates. */
    public void draw(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {}

    /** Explicit deep copy (replaces reflection in Widget.copy). */
    public CGUIComponent copy() {
        CGUIComponent c = new CGUIComponent() {};
        copyShared(c);
        return c;
    }

    protected final void copyShared(CGUIComponent dst) {
        dst.enabled = enabled;
        dst.zLevel = zLevel;
        dst.widget = widget;
    }
}
