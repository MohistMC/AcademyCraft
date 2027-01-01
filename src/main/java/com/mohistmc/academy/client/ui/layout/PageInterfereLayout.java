package com.mohistmc.academy.client.ui.layout;

import cn.lambdalib2.cgui.component.Transform;
import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiDefaults;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/rework/page_interfere.xml */
@OnlyIn(Dist.CLIENT)
public final class PageInterfereLayout implements UiLayout {

    public UiRef.WidgetRef main;
    public UiRef.TextureRef mainTexture;
    public UiRef.WidgetRef mainUiBlock;
    public UiRef.TextureRef mainUiBlockTexture;
    public UiRef.WidgetRef mainPanelWhitelist;
    public UiRef.WidgetRef mainPanelWhitelistBtnUp;
    public UiRef.TextureRef mainPanelWhitelistBtnUpTexture;
    public UiRef.TintRef mainPanelWhitelistBtnUpTint;
    public UiRef.WidgetRef mainPanelWhitelistBtnDown;
    public UiRef.TextureRef mainPanelWhitelistBtnDownTexture;
    public UiRef.TintRef mainPanelWhitelistBtnDownTint;
    public UiRef.WidgetRef mainPanelWhitelistBtnRemove;
    public UiRef.TextureRef mainPanelWhitelistBtnRemoveTexture;
    public UiRef.TintRef mainPanelWhitelistBtnRemoveTint;
    public UiRef.WidgetRef mainPanelWhitelistBtnAdd;
    public UiRef.TextureRef mainPanelWhitelistBtnAddTexture;
    public UiRef.TintRef mainPanelWhitelistBtnAddTint;
    public UiRef.WidgetRef mainPanelWhitelistZoneWhitelist;
    public UiRef.WidgetRef mainPanelWhitelistZoneWhitelistElement;
    public UiRef.TextureRef mainPanelWhitelistZoneWhitelistElementTexture;
    public UiRef.WidgetRef mainPanelWhitelistZoneWhitelistElementElementLogo;
    public UiRef.TextureRef mainPanelWhitelistZoneWhitelistElementElementLogoTexture;
    public UiRef.WidgetRef mainPanelWhitelistZoneWhitelistElementElementName;
    public UiRef.TextBoxRef mainPanelWhitelistZoneWhitelistElementElementNameText;
    public UiRef.WidgetRef mainPanelConfig;
    public UiRef.WidgetRef mainPanelConfigElementSwitch;
    public UiRef.WidgetRef mainPanelConfigElementSwitchElementName;
    public UiRef.TextBoxRef mainPanelConfigElementSwitchElementNameText;
    public UiRef.WidgetRef mainPanelConfigElementSwitchElementBtnSwitch;
    public UiRef.TextureRef mainPanelConfigElementSwitchElementBtnSwitchTexture;
    public UiRef.WidgetRef mainPanelConfigElementRange;
    public UiRef.WidgetRef mainPanelConfigElementRangeElementName;
    public UiRef.TextBoxRef mainPanelConfigElementRangeElementNameText;
    public UiRef.WidgetRef mainPanelConfigElementRangeElementBtnLeft;
    public UiRef.TextureRef mainPanelConfigElementRangeElementBtnLeftTexture;
    public UiRef.TintRef mainPanelConfigElementRangeElementBtnLeftTint;
    public UiRef.WidgetRef mainPanelConfigElementRangeElementBtnRight;
    public UiRef.TextureRef mainPanelConfigElementRangeElementBtnRightTexture;
    public UiRef.TintRef mainPanelConfigElementRangeElementBtnRightTint;
    public UiRef.WidgetRef mainPanelConfigElementRangeElementTextRange;
    public UiRef.TextBoxRef mainPanelConfigElementRangeElementTextRangeText;

    @Override
    public void build(UiBuilder b) {
        b.widget("main", w -> {
            main = w.reference();
            w.size(176.0, 187.0).center();
            mainTexture = w.texture("academy:textures/guis/parent/parent_background.png");
            w.widget("ui_block", c1 -> {
                mainUiBlock = c1.reference();
                c1.size(176.0, 187.0).center();
                mainUiBlockTexture = c1.texture("academy:textures/guis/ui/ui_interfere.png");
            });
            w.widget("panel_whitelist", c2 -> {
                mainPanelWhitelist = c2.reference();
                c2.size(160.0, 80.0).pos(0.0, 28.0).center();
                c2.widget("btn_up", c23 -> {
                    mainPanelWhitelistBtnUp = c23.reference();
                    c23.size(16.0, 16.0).pos(0.0, 13.0).align(Transform.Align.RIGHT, Transform.VAlign.TOP);
                    mainPanelWhitelistBtnUpTexture = c23.texture("academy:textures/guis/button/button_arrowupb.png");
                    mainPanelWhitelistBtnUpTexture.color(UiDefaults.argb(255, 255, 255, 178));
                    mainPanelWhitelistBtnUpTint = c23.tint(UiDefaults.argb(255, 255, 255, 178), UiDefaults.argb(255, 255, 255, 255), true);
                });
                c2.widget("btn_down", c24 -> {
                    mainPanelWhitelistBtnDown = c24.reference();
                    c24.size(16.0, 16.0).pos(0.0, -1.0).align(Transform.Align.RIGHT, Transform.VAlign.BOTTOM);
                    mainPanelWhitelistBtnDownTexture = c24.texture("academy:textures/guis/button/button_arrowdownb.png");
                    mainPanelWhitelistBtnDownTexture.color(UiDefaults.argb(255, 255, 255, 178));
                    mainPanelWhitelistBtnDownTint = c24.tint(UiDefaults.argb(255, 255, 255, 178), UiDefaults.argb(255, 255, 255, 255), true);
                });
                c2.widget("btn_remove", c25 -> {
                    mainPanelWhitelistBtnRemove = c25.reference();
                    c25.size(12.0, 12.0).pos(24.0, 0.0);
                    mainPanelWhitelistBtnRemoveTexture = c25.texture("academy:textures/guis/button/button_remove.png");
                    mainPanelWhitelistBtnRemoveTexture.color(UiDefaults.argb(255, 255, 255, 178));
                    mainPanelWhitelistBtnRemoveTint = c25.tint(UiDefaults.argb(255, 255, 255, 178), UiDefaults.argb(255, 255, 255, 255), true);
                });
                c2.widget("btn_add", c26 -> {
                    mainPanelWhitelistBtnAdd = c26.reference();
                    c26.size(12.0, 12.0).pos(4.0, 0.0);
                    mainPanelWhitelistBtnAddTexture = c26.texture("academy:textures/guis/button/button_add.png");
                    mainPanelWhitelistBtnAddTexture.color(UiDefaults.argb(255, 255, 255, 178));
                    mainPanelWhitelistBtnAddTint = c26.tint(UiDefaults.argb(255, 255, 255, 178), UiDefaults.argb(255, 255, 255, 255), true);
                });
                c2.widget("zone_whitelist", c27 -> {
                    mainPanelWhitelistZoneWhitelist = c27.reference();
                    c27.size(140.0, 64.0).pos(0.0, -3.0).align(Transform.Align.LEFT, Transform.VAlign.BOTTOM);
                    c27.widget("element", c278 -> {
                        mainPanelWhitelistZoneWhitelistElement = c278.reference();
                        c278.size(150.0, 16.0).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                        mainPanelWhitelistZoneWhitelistElementTexture = c278.texture("academy:textures/guis/element/element_background300x32.png");
                        c278.widget("element_logo", c2789 -> {
                            mainPanelWhitelistZoneWhitelistElementElementLogo = c2789.reference();
                            c2789.size(12.0, 12.0).pos(10.0, 0.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                            mainPanelWhitelistZoneWhitelistElementElementLogoTexture = c2789.texture("academy:textures/guis/icons/icon_whitelist_single.png");
                        });
                        c278.widget("element_name", c27810 -> {
                            mainPanelWhitelistZoneWhitelistElementElementName = c27810.reference();
                            c27810.size(110.0, 12.0).pos(-10.0, 0.0).align(Transform.Align.RIGHT, Transform.VAlign.CENTER).doesListenKey(false);
                            mainPanelWhitelistZoneWhitelistElementElementNameText = c27810.text("FatWolf");
                            mainPanelWhitelistZoneWhitelistElementElementNameText.font("AC_Normal");
                            mainPanelWhitelistZoneWhitelistElementElementNameText.emit(true);
                        });
                    });
                });
            });
            w.widget("panel_config", c11 -> {
                mainPanelConfig = c11.reference();
                c11.size(160.0, 32.0).pos(0.0, 25.0).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                c11.widget("element_switch", c1112 -> {
                    mainPanelConfigElementSwitch = c1112.reference();
                    c1112.size(160.0, 16.0).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                    c1112.widget("element_name", c111213 -> {
                        mainPanelConfigElementSwitchElementName = c111213.reference();
                        c111213.size(40.0, 14.0).pos(0.0, 1.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                        mainPanelConfigElementSwitchElementNameText = c111213.text("Swtich:");
                        mainPanelConfigElementSwitchElementNameText.font("AC_Normal");
                        mainPanelConfigElementSwitchElementNameText.emit(true);
                    });
                    c1112.widget("element_btn_switch", c111214 -> {
                        mainPanelConfigElementSwitchElementBtnSwitch = c111214.reference();
                        c111214.size(16.0, 16.0).pos(40.0, 0.0);
                        mainPanelConfigElementSwitchElementBtnSwitchTexture = c111214.texture("academy:textures/guis/button/button_switch_on.png");
                    });
                });
                c11.widget("element_range", c1115 -> {
                    mainPanelConfigElementRange = c1115.reference();
                    c1115.size(160.0, 16.0).align(Transform.Align.CENTER, Transform.VAlign.BOTTOM);
                    c1115.widget("element_name", c111516 -> {
                        mainPanelConfigElementRangeElementName = c111516.reference();
                        c111516.size(40.0, 14.0).pos(0.0, 1.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                        mainPanelConfigElementRangeElementNameText = c111516.text("Range:");
                        mainPanelConfigElementRangeElementNameText.font("AC_Normal");
                        mainPanelConfigElementRangeElementNameText.emit(true);
                    });
                    c1115.widget("element_btn_left", c111517 -> {
                        mainPanelConfigElementRangeElementBtnLeft = c111517.reference();
                        c111517.size(16.0, 16.0).pos(40.0, 0.0);
                        mainPanelConfigElementRangeElementBtnLeftTexture = c111517.texture("academy:textures/guis/button/button_arrowlefta.png");
                        mainPanelConfigElementRangeElementBtnLeftTexture.color(UiDefaults.argb(255, 255, 255, 178));
                        mainPanelConfigElementRangeElementBtnLeftTint = c111517.tint(UiDefaults.argb(255, 255, 255, 178), UiDefaults.argb(255, 255, 255, 255), true);
                    });
                    c1115.widget("element_btn_right", c111518 -> {
                        mainPanelConfigElementRangeElementBtnRight = c111518.reference();
                        c111518.size(16.0, 16.0).pos(100.0, 0.0);
                        mainPanelConfigElementRangeElementBtnRightTexture = c111518.texture("academy:textures/guis/button/button_arrowrighta.png");
                        mainPanelConfigElementRangeElementBtnRightTexture.color(UiDefaults.argb(255, 255, 255, 178));
                        mainPanelConfigElementRangeElementBtnRightTint = c111518.tint(UiDefaults.argb(255, 255, 255, 178), UiDefaults.argb(255, 255, 255, 255), true);
                    });
                    c1115.widget("element_text_range", c111519 -> {
                        mainPanelConfigElementRangeElementTextRange = c111519.reference();
                        c111519.size(44.0, 16.0).pos(56.0, 1.0);
                        mainPanelConfigElementRangeElementTextRangeText = c111519.text("16");
                        mainPanelConfigElementRangeElementTextRangeText.align("CENTER", "CENTER");
                        mainPanelConfigElementRangeElementTextRangeText.font("AC_Normal");
                        mainPanelConfigElementRangeElementTextRangeText.emit(true);
                    });
                });
            });
        });
    }
}
