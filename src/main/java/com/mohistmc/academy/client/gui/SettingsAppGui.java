package com.mohistmc.academy.client.gui;

import cn.lambdalib2.cgui.Widget;
import cn.lambdalib2.cgui.component.DragBar;
import cn.lambdalib2.cgui.component.DrawTexture;
import cn.lambdalib2.cgui.component.ElementList;
import cn.lambdalib2.cgui.component.TextBox;
import com.mohistmc.academy.client.KeyInputHandler;
import com.mohistmc.academy.config.ClientSettings;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.lwjgl.glfw.GLFW;

/** Settings App driven by guis/settings.xml, ported from 1.12.2 SettingsUI (ElementList + scrollbar). */
@OnlyIn(Dist.CLIENT)
public class SettingsAppGui extends AcademyCGuiScreen {

    private static final int COLOR_NORMAL = 0xC8C8C8C8;
    private static final int COLOR_EDIT = 0xC8FB8525;
    private static final ResourceLocation CHECK_TRUE =
            ResourceLocation.fromNamespaceAndPath("academy", "textures/guis/check_true.png");
    private static final ResourceLocation CHECK_FALSE =
            ResourceLocation.fromNamespaceAndPath("academy", "textures/guis/check_false.png");

    private static final class KeyRow {
        final KeyMapping mapping;
        final TextBox box;

        KeyRow(KeyMapping mapping, TextBox box) {
            this.mapping = mapping;
            this.box = box;
        }
    }

    private final List<KeyRow> keyRows = new ArrayList<>();
    private KeyRow editing;
    private ElementList elementList;
    private DragBar scrollBar;

    public SettingsAppGui() {
        super(Component.translatable("item.academy.app_settings"));
    }

    @Override
    protected void initGui() {
        loadGui("guis/settings.xml");
        Widget main = widget("main");
        Widget area = widget("main/area");
        Widget tCheckbox = widget("t_checkbox");
        Widget tCathead = widget("t_cathead");
        Widget tKey = widget("t_key");
        Widget tCallback = widget("t_callback");
        if (main == null || area == null || tCheckbox == null || tCathead == null
                || tKey == null || tCallback == null) return;
        // Templates stay out of the live widget tree, exactly like 1.12.2 document.getWidget("main").copy().
        gui.root.removeWidget("t_checkbox");
        gui.root.removeWidget("t_cathead");
        gui.root.removeWidget("t_key");
        gui.root.removeWidget("t_callback");

        elementList = new ElementList();
        area.addComponent(elementList);

        addCategoryHead(tCathead, "keys");
        addKeyRow(tKey, "open_data_terminal", KeyInputHandler.OPEN_TERMINAL);
        addKeyRow(tKey, "edit_preset", KeyInputHandler.OPEN_SKILL_SLOT);
        addKeyRow(tKey, "switch_preset", KeyInputHandler.SWITCH_PRESET);
        addKeyRow(tKey, "ability_activation", KeyInputHandler.TOGGLE_ABILITY);
        KeyMapping[] skillKeys = KeyInputHandler.getSkillKeys();
        for (int i = 0; i < skillKeys.length; i++) {
            addKeyRow(tKey, "ability_" + i, skillKeys[i]);
        }
        addPlaceholder();

        Minecraft mc = Minecraft.getInstance();
        boolean singlePlayer = mc.hasSingleplayerServer();
        addCategoryHead(tCathead, "generic");
        if (singlePlayer) {
            addCheckboxRow(tCheckbox, "attackPlayer", ClientSettings.ATTACK_PLAYER);
            addCheckboxRow(tCheckbox, "destroyBlocks", ClientSettings.DESTROY_BLOCKS);
        }
        addCheckboxRow(tCheckbox, "headsOrTails", ClientSettings.HEADS_OR_TAILS);
        addCheckboxRow(tCheckbox, "useMouseWheel", ClientSettings.USE_MOUSE_WHEEL);
        addPlaceholder();

        addCategoryHead(tCathead, "misc");
        addCallbackRow(tCallback, "edit_ui", () -> Minecraft.getInstance().setScreen(new HudLayoutGui()));
        addPlaceholder();

        Widget barWidget = widget("main/scrollbar");
        if (barWidget != null) {
            scrollBar = barWidget.getComponent(DragBar.class);
            if (scrollBar != null) {
                barWidget.listenDrag((mx, my) -> syncScroll());
            }
        }
        syncScroll();
    }

    private void addCategoryHead(Widget template, String category) {
        Widget head = template.copy();
        TextBox text = head.getWidget("text") == null ? null : head.getWidget("text").getComponent(TextBox.class);
        if (text != null) {
            text.localized = true;
            text.setContent("ac.settings.cat." + category);
        }
        elementList.addWidget(head);
    }

    private void addKeyRow(Widget template, String id, KeyMapping mapping) {
        Widget row = template.copy();
        TextBox label = row.getWidget("text") == null ? null : row.getWidget("text").getComponent(TextBox.class);
        if (label != null) {
            label.localized = true;
            label.setContent("ac.settings.prop." + id);
        }
        Widget key = row.getWidget("key");
        if (key == null) {
            elementList.addWidget(row);
            return;
        }
        TextBox keyBox = key.getComponent(TextBox.class);
        if (keyBox == null) {
            elementList.addWidget(row);
            return;
        }
        keyBox.localized = false;
        keyBox.color = COLOR_NORMAL;
        KeyRow keyRow = new KeyRow(mapping, keyBox);
        keyRows.add(keyRow);
        updateKeyName(keyRow);
        key.listenClick(() -> startEditing(keyRow));
        elementList.addWidget(row);
    }

    private void addCheckboxRow(Widget template, String id, String settingId) {
        Widget row = template.copy();
        TextBox label = row.getWidget("text") == null ? null : row.getWidget("text").getComponent(TextBox.class);
        if (label != null) {
            label.localized = true;
            label.setContent("ac.settings.prop." + id);
        }
        Widget box = row.getWidget("box");
        if (box != null) {
            DrawTexture tex = box.getComponent(DrawTexture.class);
            if (tex != null) tex.setTexture(ClientSettings.get(settingId) ? CHECK_TRUE : CHECK_FALSE);
            box.listenClick(() -> {
                boolean value = !ClientSettings.get(settingId);
                ClientSettings.set(settingId, value);
                if (tex != null) tex.setTexture(value ? CHECK_TRUE : CHECK_FALSE);
            });
        }
        elementList.addWidget(row);
    }

    private void addCallbackRow(Widget template, String id, Runnable action) {
        Widget row = template.copy();
        TextBox label = row.getWidget("text") == null ? null : row.getWidget("text").getComponent(TextBox.class);
        if (label != null) {
            label.localized = true;
            label.setContent("ac.settings.prop." + id);
        }
        Widget button = row.getWidget("button");
        if (button != null) button.listenClick(action);
        elementList.addWidget(row);
    }

    private void addPlaceholder() {
        Widget placeholder = new Widget();
        placeholder.transform().width = 10;
        placeholder.transform().height = 20;
        elementList.addWidget(placeholder);
    }

    private void syncScroll() {
        if (scrollBar == null || elementList == null) return;
        elementList.setProgress((int) (elementList.getMaxProgress() * scrollBar.getProgress()));
    }

    private void startEditing(KeyRow row) {
        if (editing != null) finishEditing(editing, null);
        editing = row;
        row.box.setContent("PRESS");
        row.box.color = COLOR_EDIT;
    }

    private void finishEditing(KeyRow row, InputConstants.Key key) {
        if (row == null) return;
        if (key != null) {
            row.mapping.setKey(key);
            KeyMapping.resetMapping();
            Minecraft.getInstance().options.save();
        }
        row.box.color = COLOR_NORMAL;
        updateKeyName(row);
        if (editing == row) editing = null;
    }

    private void updateKeyName(KeyRow row) {
        row.box.setContent(keyName(row.mapping.getKey()));
    }

    private static String keyName(InputConstants.Key key) {
        if (key.getType() == InputConstants.Type.MOUSE) {
            return key.getValue() >= 0 ? "BUTTON" + (key.getValue() + 1) : "NONE";
        }
        int code = key.getValue();
        String special = switch (code) {
            case GLFW.GLFW_KEY_LEFT_ALT -> "LMENU";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "RMENU";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCONTROL";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCONTROL";
            default -> null;
        };
        if (special != null) return special;
        if (code <= 0) return "NONE";
        String glfw = GLFW.glfwGetKeyName(code, 0);
        if (glfw != null) return glfw.toUpperCase(Locale.ROOT);
        return key.getDisplayName().getString().toUpperCase(Locale.ROOT);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (editing != null && button >= 0 && button <= 2) {
            finishEditing(editing, InputConstants.Type.MOUSE.getOrCreate(button));
            return true;
        }
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        syncScroll();
        return handled;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        boolean handled = super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        syncScroll();
        return handled;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollBar != null && elementList != null && elementList.getMaxProgress() > 0) {
            scrollBar.setValue(scrollBar.value - scrollY * 40.0);
            syncScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (editing != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                finishEditing(editing, null);
            } else {
                finishEditing(editing, InputConstants.Type.KEYSYM.getOrCreate(keyCode));
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
