package cn.lambdalib2.cgui;

import cn.lambdalib2.cgui.component.Transform;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.glfw.GLFW;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 1.12.2 CGuiScreen equivalent, scales the old CGUI canvas to fit the current window. */
@OnlyIn(Dist.CLIENT)
public abstract class CGuiScreen extends Screen {

    protected final CGui gui = new CGui();
    protected boolean centerGui = true;
    /** 1.12.2 GuiTutorial: scale the whole CGUI canvas to screen width (REF_WIDTH = 480). */
    protected boolean fullscreenFit = false;
    protected int originX = 0;
    protected int originY = 0;
    protected float uiScale = 1.0f;
    protected double canvasW = 0;
    protected double canvasH = 0;
    protected AbstractContainerMenu containerMenu;
    protected boolean drawSlots = false;
    /** Enables the 1.12.2 TerminalUI floating/tilted perspective look. */
    protected boolean floating3D = false;
    /** 1.12.2 TerminalUI anchors the terminal on the right side, not screen center. */
    protected boolean rightSideAnchor = false;
    /** 1.12.2 screens that lay widgets out in full screen coordinates (CGui.resize(width,height)). */
    protected boolean screenSpaceRoot = false;
    protected float tiltX = 0, tiltY = 0;
    private final Matrix4f viewMatrix = new Matrix4f();
    private int clickedSlotIndex = -1;
    private int clickedButton = -1;
    private Slot hoveredSlot;

    protected CGuiScreen(Component title) {
        super(title);
    }

    @Override
    protected void init() {
        super.init();
        gui.clear();
        initGui();
        computeOrigin();
    }

    @Override
    public void resize(Minecraft mc, int width, int height) {
        super.resize(mc, width, height);
        computeOrigin();
    }

    /** 1.12.2 CGuiScreen dim colour drawn behind CGUI windows. */
    protected int dimColor() {
        return 0x55000000;
    }

    /** Computes the old CGUI canvas size and a uniform scale that fits the screen. */
    protected void computeOrigin() {
        if (screenSpaceRoot) {
            canvasW = Math.max(1, this.width);
            canvasH = Math.max(1, this.height);
            uiScale = 1.0f;
            originX = 0;
            originY = 0;
            viewMatrix.identity();
            return;
        }
        double minX = 0, minY = 0, maxX = 0, maxY = 0;
        double rootScale = 1.0;
        for (Widget child : gui.root.children.values()) {
            Transform t = child.transform();
            if (t == null || !t.doesDraw) continue;
            // 1.12.2 XML files keep template/prototype widgets (t_*, editbox) at root;
            // they are copied at runtime and must not inflate the canvas bounds.
            if (child.name != null && (child.name.startsWith("t_") || child.name.equals("editbox"))) continue;
            rootScale = Math.max(rootScale, t.scale);
            double[] pos = t.resolve(0, 0);
            minX = Math.min(minX, pos[0]);
            minY = Math.min(minY, pos[1]);
            maxX = Math.max(maxX, pos[0] + t.effectiveWidth());
            maxY = Math.max(maxY, pos[1] + t.effectiveHeight());
        }
        canvasW = maxX - minX;
        canvasH = maxY - minY;
        uiScale = 1.0f;
        if (rightSideAnchor && canvasW > 0 && canvasH > 0) {
            // 1.12.2 TerminalUI.draw: 50deg FOV, glTranslated(.35*aspect, 1.2, -4),
            // scale=1/310 -> upper-left at (59.4%, 17.8%), height ~64% of screen.
            uiScale = (float) Math.max(0.25, Math.min(1.0, (this.height * 0.64) / canvasH));
            originX = (int) (this.width * 0.594 - minX * uiScale);
            originY = (int) (this.height * 0.178 - minY * uiScale);
        } else if (canvasW > 0 && canvasH > 0) {
            if (fullscreenFit) {
                uiScale = (float) (this.width / 480.0);
            } else {
                uiScale = (float) Math.min(1.0, Math.min((this.width - 16) / canvasW, (this.height - 16) / canvasH));
                uiScale = Math.max(0.25f, uiScale);
            }
            originX = centerGui ? (int) ((this.width - canvasW * uiScale) / 2 - minX * uiScale) : 0;
            originY = centerGui ? (int) ((this.height - canvasH * uiScale) / 2 - minY * uiScale) : 0;
        } else {
            // Zero-size root (e.g. loctele_new layout root 0x0 scale=0.24): center on screen.
            uiScale = fullscreenFit ? (float) (this.width / 480.0) : (float) rootScale;
            originX = centerGui ? this.width / 2 : 0;
            originY = centerGui ? this.height / 2 : 0;
        }
        viewMatrix.identity().translate(originX, originY, 0).scale(uiScale, uiScale, 1);
    }

    /** Populates the CGui widget tree (equivalent to old CGuiScreen.initGui). */
    protected abstract void initGui();

    protected void bindMenu(AbstractContainerMenu menu) {
        this.containerMenu = menu;
        this.drawSlots = true;
    }

    protected double localX(double mouseX) {
        return toLocal(mouseX, mouseYCache)[0];
    }

    protected double localY(double mouseY) {
        return toLocal(mouseXCache, mouseY)[1];
    }

    private double mouseXCache, mouseYCache;

    /** Maps absolute screen coordinates into CGUI canvas coordinates (inverse of the render transform). */
    protected double[] toLocal(double mouseX, double mouseY) {
        mouseXCache = mouseX;
        mouseYCache = mouseY;
        if (!floating3D) {
            return new double[]{(mouseX - originX) / uiScale, (mouseY - originY) / uiScale};
        }
        Matrix4f inv = new Matrix4f(viewMatrix).invert();
        Vector4f v = new Vector4f((float) mouseX, (float) mouseY, 0f, 1f).mul(inv);
        return new double[]{v.x, v.y};
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        mouseXCache = mouseX;
        mouseYCache = mouseY;
        // 1.12.2 CGuiScreen dims the world behind CGUI windows with a flat dark overlay.
        if (!floating3D) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            graphics.fill(0, 0, this.width, this.height, dimColor());
        }
        graphics.pose().pushPose();
        if (floating3D) {
            float targetY = (float) ((mouseX - this.width / 2.0) / Math.max(1, this.width));
            float targetX = (float) ((mouseY - this.height / 2.0) / Math.max(1, this.height));
            tiltY += (targetY - tiltY) * 0.1f;
            tiltX += (targetX - tiltX) * 0.1f;
            double cx = originX + canvasW * uiScale / 2;
            double cy = originY + canvasH * uiScale / 2;
            graphics.pose().translate(cx, cy, 0);
            Matrix4f m = graphics.pose().last().pose();
            m.rotate((float) Math.toRadians(-1.6f), 0, 0, 1);
            m.scale((float) (1 - Math.abs(tiltY) * 0.10), (float) (1 - Math.abs(tiltX) * 0.08), 1);
            Matrix4f shear = new Matrix4f();
            shear.set(0, 1, (float) (tiltY * 0.30));
            shear.set(1, 0, (float) (tiltX * 0.20));
            m.mul(shear);
            graphics.pose().translate(-cx, -cy, 0);
        }
        graphics.pose().translate(originX, originY, 0);
        graphics.pose().scale(uiScale, uiScale, 1.0f);
        viewMatrix.set(graphics.pose().last().pose());
        double[] local = toLocal(mouseX, mouseY);
        gui.render(graphics, (int) local[0], (int) local[1], partialTick, 0, 0,
                screenSpaceRoot ? this.width : 0, screenSpaceRoot ? this.height : 0);
        if (drawSlots && containerMenu != null) {
            hoveredSlot = findSlot(localX(mouseX), localY(mouseY));
            for (Slot slot : containerMenu.slots) {
                if (!slot.isActive()) continue; // 1.12.2 ContainerUI.isSlotActive hides slots on wireless pages
                if (slot == hoveredSlot) {
                    graphics.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0x80FFFFFF);
                }
                if (!slot.getItem().isEmpty()) {
                    graphics.renderItem(slot.getItem(), slot.x, slot.y);
                    graphics.renderItemDecorations(this.font, slot.getItem(), slot.x, slot.y);
                }
            }
        }
        graphics.pose().popPose();
        // 1.12.2 CGuiScreenContainer: super.drawScreen + renderHoveredToolTip.
        if (drawSlots && containerMenu != null && containerMenu.getCarried().isEmpty()
                && hoveredSlot != null && hoveredSlot.hasItem()) {
            graphics.renderTooltip(this.font, hoveredSlot.getItem(), mouseX, mouseY);
        }
        if (drawSlots && containerMenu != null && !containerMenu.getCarried().isEmpty()) {
            graphics.renderItem(containerMenu.getCarried(), mouseX - 8, mouseY - 8);
            graphics.renderItemDecorations(this.font, containerMenu.getCarried(), mouseX - 8, mouseY - 8);
        }
    }

    private Slot findSlot(double lx, double ly) {
        if (!drawSlots || containerMenu == null) return null;
        for (Slot slot : containerMenu.slots) {
            if (slot.isActive() && lx >= slot.x && lx < slot.x + 16 && ly >= slot.y && ly < slot.y + 16) {
                return slot;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        mouseXCache = mouseX;
        mouseYCache = mouseY;
        double[] local = toLocal(mouseX, mouseY);
        double lx = local[0], ly = local[1];
        Slot slot = findSlot(lx, ly);
        if (slot != null && button >= 0 && button <= 2) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.gameMode != null && mc.player != null) {
                ClickType type = button == 2 || (button == 0 && hasShiftDown())
                        ? ClickType.QUICK_MOVE : ClickType.PICKUP;
                mc.gameMode.handleInventoryMouseClick(containerMenu.containerId,
                        slot.index, button, type, mc.player);
                clickedSlotIndex = slot.index;
                clickedButton = button;
                return true;
            }
        }
        if ((button == 0 || button == 1) && gui.mouseClicked(lx, ly, button, 0, 0,
                screenSpaceRoot ? this.width : 0, screenSpaceRoot ? this.height : 0)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (clickedSlotIndex < 0) {
            gui.mouseDragged(localX(mouseX), localY(mouseY));
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        gui.mouseReleased();
        if (clickedSlotIndex >= 0 && button == clickedButton && drawSlots && containerMenu != null) {
            Minecraft mc = Minecraft.getInstance();
            Slot target = findSlot(localX(mouseX), localY(mouseY));
            if (mc.gameMode != null && mc.player != null) {
                if (target != null && target.index != clickedSlotIndex) {
                    mc.gameMode.handleInventoryMouseClick(containerMenu.containerId,
                            target.index, button, ClickType.PICKUP, mc.player);
                } else if (target == null && !containerMenu.getCarried().isEmpty()) {
                    mc.gameMode.handleInventoryMouseClick(containerMenu.containerId,
                            -999, 0, ClickType.PICKUP, mc.player);
                }
            }
            clickedSlotIndex = -1;
            clickedButton = -1;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (gui.keyPressed(keyCode, scanCode, modifiers)) return true;
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && onEscape()) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Hook for subclasses to handle ESC after CGUI widgets had a chance to consume it. */
    protected boolean onEscape() {
        return false;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (gui.charTyped(chr, modifiers)) return true;
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
