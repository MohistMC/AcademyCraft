package cn.lambdalib2.cgui.component;

/** Transform component, directly mapped from 1.12.2 CGUI XML. */
public class Transform extends CGUIComponent {

    public enum Align { LEFT, CENTER, RIGHT }
    public enum VAlign { TOP, CENTER, BOTTOM }

    public double width = 0;
    public double height = 0;
    public double x = 0;
    public double y = 0;
    public double pivotX = 0;
    public double pivotY = 0;
    public double scale = 1.0;
    public boolean doesDraw = true;
    public boolean doesListenKey = true;
    public Align alignWidth = Align.LEFT;
    public VAlign alignHeight = VAlign.TOP;

    /** Rendered size after scale (old CGUI aligns widgets by their scaled bounds). */
    public double effectiveWidth() { return width * scale; }
    public double effectiveHeight() { return height * scale; }

    /** Computes absolute position relative to parent origin. */
    public double[] resolve(double parentW, double parentH) {
        double ew = effectiveWidth();
        double eh = effectiveHeight();
        double rx = switch (alignWidth) {
            case LEFT -> x;
            case CENTER -> parentW / 2.0 + x - ew / 2.0;
            case RIGHT -> parentW + x - ew;
        };
        double ry = switch (alignHeight) {
            case TOP -> y;
            case CENTER -> parentH / 2.0 + y - eh / 2.0;
            case BOTTOM -> parentH + y - eh;
        };
        return new double[]{rx, ry};
    }

    @Override
    public Transform copy() {
        Transform c = new Transform();
        copyShared(c);
        c.width = width;
        c.height = height;
        c.x = x;
        c.y = y;
        c.pivotX = pivotX;
        c.pivotY = pivotY;
        c.scale = scale;
        c.doesDraw = doesDraw;
        c.doesListenKey = doesListenKey;
        c.alignWidth = alignWidth;
        c.alignHeight = alignHeight;
        return c;
    }
}
