package com.mohistmc.academy.client.ui.layout;

import cn.lambdalib2.cgui.component.Transform;
import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiDefaults;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/loctele_new.xml */
@OnlyIn(Dist.CLIENT)
public final class LocteleNewLayout implements UiLayout {

    public UiRef.WidgetRef root;
    public UiRef.WidgetRef rootMenu;
    public UiRef.OutlineRef rootMenuOutline;
    public UiRef.TextureRef rootMenuTexture;
    public UiRef.WidgetRef rootMenuList;
    public UiRef.WidgetRef rootMenuListElemTemplate;
    public UiRef.WidgetRef rootMenuListElemTemplateText;
    public UiRef.TextBoxRef rootMenuListElemTemplateTextText;
    public UiRef.WidgetRef rootMenuListElemTemplateBtnTeleport;
    public UiRef.TextureRef rootMenuListElemTemplateBtnTeleportTexture;
    public UiRef.WidgetRef rootMenuListElemTemplateBtnRemove;
    public UiRef.TextureRef rootMenuListElemTemplateBtnRemoveTexture;
    public UiRef.WidgetRef rootMenuListAddTemplate;
    public UiRef.TintRef rootMenuListAddTemplateTint;
    public UiRef.WidgetRef rootMenuListAddTemplateInputText;
    public UiRef.TextBoxRef rootMenuListAddTemplateInputTextText;
    public UiRef.WidgetRef rootMenuListAddTemplateBtnConfirm;
    public UiRef.TextureRef rootMenuListAddTemplateBtnConfirmTexture;
    public UiRef.WidgetRef rootInfo;
    public UiRef.OutlineRef rootInfoOutline;
    public UiRef.TextureRef rootInfoTexture;

    @Override
    public void build(UiBuilder b) {
        b.widget("root", w -> {
            root = w.reference();
            w.scale(0.24).center();
            w.widget("menu", c1 -> {
                rootMenu = c1.reference();
                c1.size(442.0, 530.0).pos(20.000000000000128, -179.1666666666667);
                rootMenuOutline = c1.outline(2, UiDefaults.argb(122, 146, 156, 158));
                rootMenuTexture = c1.noTexture();
                rootMenuTexture.color(UiDefaults.argb(53, 53, 53, 128));
                c1.widget("list", c12 -> {
                    rootMenuList = c12.reference();
                    c12.size(442.00000000000006, 509.7777777777778).pos(0.0, 18.00000000000001);
                    c12.widget("elem_template", c123 -> {
                        rootMenuListElemTemplate = c123.reference();
                        c123.size(442.0, 80.0);
                        c123.widget("text", c1234 -> {
                            rootMenuListElemTemplateText = c1234.reference();
                            c1234.size(377.77777777777777, 55.55555555555556).pos(45.27777777777767, 16.12698412698411).doesListenKey(false);
                            rootMenuListElemTemplateTextText = c1234.text("blabla");
                            rootMenuListElemTemplateTextText.fontSize(43.0f);
                            rootMenuListElemTemplateTextText.font("AC_Normal");
                            rootMenuListElemTemplateTextText.color(UiDefaults.argb(193, 207, 213, 255));
                            rootMenuListElemTemplateTextText.emit(true);
                        });
                        c123.widget("btn_teleport", c1235 -> {
                            rootMenuListElemTemplateBtnTeleport = c1235.reference();
                            c1235.size(33.333333333333336, 33.333333333333336).pos(335.0, 29.916666666666636);
                            rootMenuListElemTemplateBtnTeleportTexture = c1235.texture("academy:textures/guis/icons/icon_location_on.png");
                        });
                        c123.widget("btn_remove", c1236 -> {
                            rootMenuListElemTemplateBtnRemove = c1236.reference();
                            c1236.size(33.333333333333336, 33.333333333333336).pos(375.0, 29.916666666666636);
                            rootMenuListElemTemplateBtnRemoveTexture = c1236.texture("academy:textures/guis/icons/icon_clear.png");
                        });
                    });
                    c12.widget("add_template", c127 -> {
                        rootMenuListAddTemplate = c127.reference();
                        c127.size(442.0, 80.0).pos(0.0, 414.2857142857142);
                        rootMenuListAddTemplateTint = c127.tint(UiDefaults.argb(255, 255, 255, 25), UiDefaults.argb(255, 255, 255, 102), false);
                        c127.widget("input_text", c1278 -> {
                            rootMenuListAddTemplateInputText = c1278.reference();
                            c1278.size(280.5555555555555, 55.55555555555556).pos(45.27777777777769, 19.69841269841268).doesListenKey(false);
                            rootMenuListAddTemplateInputTextText = c1278.text("Add...");
                            rootMenuListAddTemplateInputTextText.fontSize(43.0f);
                            rootMenuListAddTemplateInputTextText.font("AC_Normal");
                            rootMenuListAddTemplateInputTextText.color(UiDefaults.argb(164, 212, 233, 127));
                            rootMenuListAddTemplateInputTextText.emit(true);
                        });
                        c127.widget("btn_confirm", c1279 -> {
                            rootMenuListAddTemplateBtnConfirm = c1279.reference();
                            c1279.size(33.333333333333336, 33.333333333333336).pos(375.8333333333332, 29.916666666666636);
                            rootMenuListAddTemplateBtnConfirmTexture = c1279.texture("academy:textures/guis/check.png");
                        });
                    });
                });
            });
            w.widget("info", c10 -> {
                rootInfo = c10.reference();
                c10.size(335.83333333333326, 191.94444444444443).pos(-23.33333333333331, -179.44444444444443).align(Transform.Align.RIGHT, Transform.VAlign.TOP);
                rootInfoOutline = c10.outline(2, UiDefaults.argb(122, 146, 156, 158));
                rootInfoTexture = c10.noTexture();
                rootInfoTexture.color(UiDefaults.argb(53, 53, 53, 128));
            });
        });
    }
}
