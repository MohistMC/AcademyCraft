package com.mohistmc.academy.client.ui.layout;

import cn.lambdalib2.cgui.component.Transform;
import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiDefaults;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/loctele.xml */
@OnlyIn(Dist.CLIENT)
public final class LocteleLayout implements UiLayout {

    public UiRef.WidgetRef inspect;
    public UiRef.WidgetRef inspectArea;
    public UiRef.TextureRef inspectAreaTexture;
    public UiRef.WidgetRef inspectAreaTLoc;
    public UiRef.TintRef inspectAreaTLocTint;
    public UiRef.WidgetRef inspectAreaTLocCancel;
    public UiRef.TextureRef inspectAreaTLocCancelTexture;
    public UiRef.TintRef inspectAreaTLocCancelTint;
    public UiRef.WidgetRef inspectAreaTLocText;
    public UiRef.TextBoxRef inspectAreaTLocTextText;
    public UiRef.WidgetRef inspectTag;
    public UiRef.TextureRef inspectTagTexture;
    public UiRef.TextBoxRef inspectTagText;
    public UiRef.WidgetRef inspectDragbar;
    public UiRef.DragBarRef inspectDragbarDragBar;
    public UiRef.TintRef inspectDragbarTint;
    public UiRef.WidgetRef add;
    public UiRef.WidgetRef addTag;
    public UiRef.TextureRef addTagTexture;
    public UiRef.TextBoxRef addTagText;
    public UiRef.WidgetRef addBack;
    public UiRef.TextureRef addBackTexture;
    public UiRef.WidgetRef addBackTextInput;
    public UiRef.TextBoxRef addBackTextInputText;
    public UiRef.TintRef addBackTextInputTint;
    public UiRef.WidgetRef addBackButton;
    public UiRef.TintRef addBackButtonTint;
    public UiRef.TextBoxRef addBackButtonText;
    public UiRef.WidgetRef addBackTextName;
    public UiRef.TextBoxRef addBackTextNameText;
    public UiRef.WidgetRef addBackTextDisabled;
    public UiRef.TextBoxRef addBackTextDisabledText;
    public UiRef.WidgetRef addBackTextCoord;
    public UiRef.TextBoxRef addBackTextCoordText;
    public UiRef.WidgetRef action;
    public UiRef.TextureRef actionTexture;
    public UiRef.WidgetRef actionTextNocp;
    public UiRef.TextBoxRef actionTextNocpText;
    public UiRef.WidgetRef actionTextDist;
    public UiRef.TextBoxRef actionTextDistText;
    public UiRef.WidgetRef actionButton;
    public UiRef.TintRef actionButtonTint;
    public UiRef.TextBoxRef actionButtonText;
    public UiRef.WidgetRef actionTextLoc;
    public UiRef.TextBoxRef actionTextLocText;
    public UiRef.WidgetRef actionTextDim;
    public UiRef.TextBoxRef actionTextDimText;

    @Override
    public void build(UiBuilder b) {
        b.widget("inspect", w -> {
            inspect = w.reference();
            w.size(100.0, 140.0).pos(-62.33333333333334, 6.666666666666629).scale(1.2).center();
            w.widget("area", c1 -> {
                inspectArea = c1.reference();
                c1.size(84.0, 115.0).pos(11.0, 26.0);
                inspectAreaTexture = c1.texture("minecraft:<null>");
                inspectAreaTexture.color(UiDefaults.argb(60, 60, 60, 140));
                c1.widget("t_loc", c12 -> {
                    inspectAreaTLoc = c12.reference();
                    c12.size(84.0, 13.0).visible(false);
                    inspectAreaTLocTint = c12.tint(UiDefaults.argb(0, 0, 0, 0), UiDefaults.argb(255, 255, 255, 20), false);
                    c12.widget("cancel", c123 -> {
                        inspectAreaTLocCancel = c123.reference();
                        c123.size(8.0, 8.0).pos(73.0, 3.0);
                        inspectAreaTLocCancelTexture = c123.texture("academy:textures/guis/location_teleport/cancel.png");
                        inspectAreaTLocCancelTexture.color(UiDefaults.argb(255, 255, 255, 180));
                        inspectAreaTLocCancelTint = c123.tint(UiDefaults.argb(255, 255, 255, 180), UiDefaults.argb(255, 255, 255, 255), true);
                    });
                    c12.widget("text", c124 -> {
                        inspectAreaTLocText = c124.reference();
                        c124.size(71.0, 13.0).pos(2.0, 0.0).doesListenKey(false);
                        inspectAreaTLocTextText = c124.text("[5] Gensokyo");
                        inspectAreaTLocTextText.font("AC_Normal");
                        inspectAreaTLocTextText.emit(true);
                    });
                });
            });
            w.widget("tag", c5 -> {
                inspectTag = c5.reference();
                c5.size(95.0, 21.0).pos(10.648148148148167, 5.439814814814816).scale(0.8);
                inspectTagTexture = c5.texture("minecraft:<null>");
                inspectTagTexture.color(UiDefaults.argb(70, 70, 70, 160));
                inspectTagText = c5.localized("ac.gui.loctele.tag0");
                inspectTagText.font("AC_Normal");
                inspectTagText.emit(true);
            });
            w.widget("dragbar", c6 -> {
                inspectDragbar = c6.reference();
                c6.size(2.0, 15.0).pos(94.99999999999999, 26.0);
                inspectDragbarDragBar = c6.dragBar(26.0, 125.5);
                inspectDragbarTint = c6.tint(UiDefaults.argb(150, 150, 150, 140), UiDefaults.argb(150, 150, 150, 180), false);
            });
        });
        b.widget("add", w -> {
            add = w.reference();
            w.size(130.0, 60.0).pos(84.37878787878788, 50.924242424242436).scale(1.1).center();
            w.widget("tag", c1 -> {
                addTag = c1.reference();
                c1.size(70.0, 13.0);
                addTagTexture = c1.texture("minecraft:<null>");
                addTagTexture.color(UiDefaults.argb(80, 80, 80, 150));
                addTagText = c1.localized("ac.gui.loctele.tag1");
                addTagText.font("AC_Normal");
                addTagText.emit(true);
            });
            w.widget("back", c2 -> {
                addBack = c2.reference();
                c2.size(135.0, 48.0).pos(0.0, 17.0);
                addBackTexture = c2.texture("minecraft:<null>");
                addBackTexture.color(UiDefaults.argb(70, 70, 70, 140));
                c2.widget("text_input", c23 -> {
                    addBackTextInput = c23.reference();
                    c23.size(100.0, 11.0).pos(27.0, 3.0);
                    addBackTextInputText = c23.text("");
                    addBackTextInputText.font("AC_Normal");
                    addBackTextInputText.editable(true);
                    addBackTextInputText.emit(true);
                    addBackTextInputTint = c23.tint(UiDefaults.argb(0, 0, 0, 50), UiDefaults.argb(0, 0, 0, 50), false);
                });
                c2.widget("button", c24 -> {
                    addBackButton = c24.reference();
                    c24.size(20.0, 10.0).pos(0.0, 36.9090909090909).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                    addBackButtonTint = c24.tint(UiDefaults.argb(30, 30, 30, 100), UiDefaults.argb(30, 30, 30, 120), false);
                    addBackButtonText = c24.text("+");
                    addBackButtonText.align("CENTER", "CENTER");
                    addBackButtonText.font("AC_Normal");
                    addBackButtonText.emit(true);
                });
                c2.widget("text_name", c25 -> {
                    addBackTextName = c25.reference();
                    c25.size(25.0, 11.0).pos(1.181818181818192, 0.27272727272728303);
                    addBackTextNameText = c25.text("Name:");
                    addBackTextNameText.align("CENTER", "CENTER");
                    addBackTextNameText.font("AC_Normal");
                    addBackTextNameText.emit(true);
                });
                c2.widget("text_disabled", c26 -> {
                    addBackTextDisabled = c26.reference();
                    c26.size(125.0, 11.0).pos(4.0, 25.0);
                    addBackTextDisabledText = c26.localized("ac.gui.loctele.warn1");
                    addBackTextDisabledText.font("AC_Normal");
                    addBackTextDisabledText.emit(true);
                });
                c2.widget("text_coord", c27 -> {
                    addBackTextCoord = c27.reference();
                    c27.size(125.0, 11.0).pos(4.0, 15.0);
                    addBackTextCoordText = c27.text("Coordinate: (233, 14, 233)");
                    addBackTextCoordText.font("AC_Normal");
                    addBackTextCoordText.emit(true);
                });
            });
        });
        b.widget("action", w -> {
            action = w.reference();
            w.size(120.0, 63.0).pos(86.62132647226983, -32.72179531160663).scale(1.06).center();
            actionTexture = w.texture("minecraft:<null>");
            actionTexture.color(UiDefaults.argb(70, 70, 70, 160));
            w.widget("text_nocp", c1 -> {
                actionTextNocp = c1.reference();
                c1.size(100.0, 10.0).pos(6.0, 35.0);
                actionTextNocpText = c1.localized("ac.gui.loctele.warn0");
                actionTextNocpText.font("AC_Normal");
                actionTextNocpText.emit(true);
            });
            w.widget("text_dist", c2 -> {
                actionTextDist = c2.reference();
                c2.size(100.0, 10.0).pos(6.0, 14.0);
                actionTextDistText = c2.text("Distance: 2403.45");
                actionTextDistText.font("AC_Normal");
                actionTextDistText.emit(true);
            });
            w.widget("button", c3 -> {
                actionButton = c3.reference();
                c3.size(35.0, 10.0).pos(0.0, 48.0).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                actionButtonTint = c3.tint(UiDefaults.argb(30, 30, 30, 100), UiDefaults.argb(30, 30, 30, 150), false);
                actionButtonText = c3.localized("ac.gui.loctele.teleport");
                actionButtonText.font("AC_Normal");
                actionButtonText.emit(true);
            });
            w.widget("text_loc", c4 -> {
                actionTextLoc = c4.reference();
                c4.size(100.0, 10.0).pos(6.0, 4.0);
                actionTextLocText = c4.text("Location: (255, 65, 33403)");
                actionTextLocText.font("AC_Normal");
                actionTextLocText.emit(true);
            });
            w.widget("text_dim", c5 -> {
                actionTextDim = c5.reference();
                c5.size(100.0, 10.0).pos(6.0, 24.0);
                actionTextDimText = c5.text("Dimension: Dim #0");
                actionTextDimText.font("AC_Normal");
                actionTextDimText.emit(true);
            });
        });
    }
}
