package cn.lambdalib2.cgui;

/** Root widget container, 1.12.2 CGUI API compatibility layer. */
public class WidgetContainer extends Widget {

    public WidgetContainer() {
        super("root");
        transform().width = 0;
        transform().height = 0;
    }

    public Widget getWidget(String path) {
        if (path == null || path.isEmpty()) return this;
        String[] parts = path.split("/");
        Widget current = null;
        for (String part : parts) {
            current = current == null ? children.get(part) : current.children.get(part);
            if (current == null) return null;
        }
        return current;
    }
}
