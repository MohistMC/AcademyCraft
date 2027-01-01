package com.mohistmc.academy.client.ui.layout;

import cn.lambdalib2.cgui.component.Transform;
import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiDefaults;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/rework/page_wireless.xml */
@OnlyIn(Dist.CLIENT)
public final class PageWirelessLayout implements UiLayout {

    public UiRef.WidgetRef main;
    public UiRef.TextureRef mainTexture;
    public UiRef.WidgetRef mainIconLogo;
    public UiRef.TextureRef mainIconLogoTexture;
    public UiRef.WidgetRef mainPanelWireless;
    public UiRef.WidgetRef mainPanelWirelessZoneElementlist;
    public UiRef.WidgetRef mainPanelWirelessZoneElementlistElement;
    public UiRef.TextureRef mainPanelWirelessZoneElementlistElementTexture;
    public UiRef.WidgetRef mainPanelWirelessZoneElementlistElementIconLogo;
    public UiRef.TextureRef mainPanelWirelessZoneElementlistElementIconLogoTexture;
    public UiRef.WidgetRef mainPanelWirelessZoneElementlistElementTextName;
    public UiRef.TextBoxRef mainPanelWirelessZoneElementlistElementTextNameText;
    public UiRef.WidgetRef mainPanelWirelessZoneElementlistElementIconKey;
    public UiRef.TextureRef mainPanelWirelessZoneElementlistElementIconKeyTexture;
    public UiRef.WidgetRef mainPanelWirelessZoneElementlistElementIconConnect;
    public UiRef.TextureRef mainPanelWirelessZoneElementlistElementIconConnectTexture;
    public UiRef.TintRef mainPanelWirelessZoneElementlistElementIconConnectTint;
    public UiRef.WidgetRef mainPanelWirelessZoneElementlistElementInputPass;
    public UiRef.TextureRef mainPanelWirelessZoneElementlistElementInputPassTexture;
    public UiRef.TextBoxRef mainPanelWirelessZoneElementlistElementInputPassText;
    public UiRef.WidgetRef mainPanelWirelessElemConnected;
    public UiRef.TextureRef mainPanelWirelessElemConnectedTexture;
    public UiRef.WidgetRef mainPanelWirelessElemConnectedIconLogo;
    public UiRef.TextureRef mainPanelWirelessElemConnectedIconLogoTexture;
    public UiRef.WidgetRef mainPanelWirelessElemConnectedTextName;
    public UiRef.TextBoxRef mainPanelWirelessElemConnectedTextNameText;
    public UiRef.WidgetRef mainPanelWirelessElemConnectedIconConnect;
    public UiRef.TextureRef mainPanelWirelessElemConnectedIconConnectTexture;
    public UiRef.TintRef mainPanelWirelessElemConnectedIconConnectTint;
    public UiRef.WidgetRef mainPanelWirelessBtnArrowup;
    public UiRef.TextureRef mainPanelWirelessBtnArrowupTexture;
    public UiRef.TintRef mainPanelWirelessBtnArrowupTint;
    public UiRef.WidgetRef mainPanelWirelessBtnArrowdown;
    public UiRef.TextureRef mainPanelWirelessBtnArrowdownTexture;
    public UiRef.TintRef mainPanelWirelessBtnArrowdownTint;
    public UiRef.WidgetRef mainPanelWirelessTextConnected;
    public UiRef.TextBoxRef mainPanelWirelessTextConnectedText;
    public UiRef.WidgetRef mainPanelWirelessTextAvailable;
    public UiRef.TextBoxRef mainPanelWirelessTextAvailableText;

    @Override
    public void build(UiBuilder b) {
        b.widget("main", w -> {
            main = w.reference();
            w.size(176.0, 187.0).center();
            mainTexture = w.texture("academy:textures/guis/parent/parent_background.png");
            w.widget("icon_logo", c1 -> {
                mainIconLogo = c1.reference();
                c1.size(16.0, 16.0).pos(10.0, 10.0);
                mainIconLogoTexture = c1.texture("academy:textures/guis/icons/icon_tonode.png");
            });
            w.widget("panel_wireless", c2 -> {
                mainPanelWireless = c2.reference();
                c2.size(165.0, 132.5859375).pos(0.0, 17.4140625).center();
                c2.widget("zone_elementlist", c23 -> {
                    mainPanelWirelessZoneElementlist = c23.reference();
                    c23.size(147.5, 115.0).pos(2.5, 15.37890625);
                    c23.widget("element", c234 -> {
                        mainPanelWirelessZoneElementlistElement = c234.reference();
                        c234.size(150.0, 16.0);
                        mainPanelWirelessZoneElementlistElementTexture = c234.texture("academy:textures/guis/element/element_background300x32.png");
                        c234.widget("icon_logo", c2345 -> {
                            mainPanelWirelessZoneElementlistElementIconLogo = c2345.reference();
                            c2345.size(12.0, 12.0).pos(8.0, 0.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                            mainPanelWirelessZoneElementlistElementIconLogoTexture = c2345.texture("academy:textures/guis/icons/icon_matrix.png");
                            mainPanelWirelessZoneElementlistElementIconLogoTexture.color(UiDefaults.argb(255, 255, 255, 178));
                        });
                        c234.widget("text_name", c2346 -> {
                            mainPanelWirelessZoneElementlistElementTextName = c2346.reference();
                            c2346.size(40.0, 8.0).pos(20.0, 0.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                            mainPanelWirelessZoneElementlistElementTextNameText = c2346.text("blalblabla");
                            mainPanelWirelessZoneElementlistElementTextNameText.fontSize(9.0f);
                            mainPanelWirelessZoneElementlistElementTextNameText.font("AC_Normal");
                            mainPanelWirelessZoneElementlistElementTextNameText.color(UiDefaults.argb(221, 221, 221, 255));
                            mainPanelWirelessZoneElementlistElementTextNameText.emit(true);
                        });
                        c234.widget("icon_key", c2347 -> {
                            mainPanelWirelessZoneElementlistElementIconKey = c2347.reference();
                            c2347.size(12.0, 12.0).pos(60.0, 0.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                            mainPanelWirelessZoneElementlistElementIconKeyTexture = c2347.texture("academy:textures/guis/icons/icon_key.png");
                            mainPanelWirelessZoneElementlistElementIconKeyTexture.color(UiDefaults.argb(255, 255, 255, 178));
                        });
                        c234.widget("icon_connect", c2348 -> {
                            mainPanelWirelessZoneElementlistElementIconConnect = c2348.reference();
                            c2348.size(12.0, 12.0).pos(125.0, 0.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                            mainPanelWirelessZoneElementlistElementIconConnectTexture = c2348.texture("academy:textures/guis/icons/icon_unconnected.png");
                            mainPanelWirelessZoneElementlistElementIconConnectTexture.color(UiDefaults.argb(255, 255, 255, 153));
                            mainPanelWirelessZoneElementlistElementIconConnectTint = c2348.tint(UiDefaults.argb(255, 255, 255, 153), UiDefaults.argb(255, 255, 255, 204), true);
                        });
                        c234.widget("input_pass", c2349 -> {
                            mainPanelWirelessZoneElementlistElementInputPass = c2349.reference();
                            c2349.size(48.0, 9.0).pos(72.5, 3.5);
                            mainPanelWirelessZoneElementlistElementInputPassTexture = c2349.noTexture();
                            mainPanelWirelessZoneElementlistElementInputPassTexture.color(UiDefaults.argb(34, 34, 34, 170));
                            mainPanelWirelessZoneElementlistElementInputPassText = c2349.text("");
                            mainPanelWirelessZoneElementlistElementInputPassText.font("AC_Normal");
                            mainPanelWirelessZoneElementlistElementInputPassText.editable(true);
                            mainPanelWirelessZoneElementlistElementInputPassText.emit(true);
                            mainPanelWirelessZoneElementlistElementInputPassText.echo('*');
                        });
                    });
                });
                c2.widget("elem_connected", c210 -> {
                    mainPanelWirelessElemConnected = c210.reference();
                    c210.size(150.0, 18.0).pos(2.0, -10.0);
                    mainPanelWirelessElemConnectedTexture = c210.texture("academy:textures/guis/element/element_background300x32.png");
                    c210.widget("icon_logo", c21011 -> {
                        mainPanelWirelessElemConnectedIconLogo = c21011.reference();
                        c21011.size(12.0, 12.0).pos(8.0, 0.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                        mainPanelWirelessElemConnectedIconLogoTexture = c21011.texture("academy:textures/guis/icons/icon_matrix.png");
                    });
                    c210.widget("text_name", c21012 -> {
                        mainPanelWirelessElemConnectedTextName = c21012.reference();
                        c21012.size(80.0, 8.0).pos(20.0, 0.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                        mainPanelWirelessElemConnectedTextNameText = c21012.text("blalblabla");
                        mainPanelWirelessElemConnectedTextNameText.fontSize(9.0f);
                        mainPanelWirelessElemConnectedTextNameText.font("AC_Normal");
                        mainPanelWirelessElemConnectedTextNameText.emit(true);
                    });
                    c210.widget("icon_connect", c21013 -> {
                        mainPanelWirelessElemConnectedIconConnect = c21013.reference();
                        c21013.size(12.0, 12.0).pos(125.0, 0.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                        mainPanelWirelessElemConnectedIconConnectTexture = c21013.texture("academy:textures/guis/icons/icon_connected.png");
                        mainPanelWirelessElemConnectedIconConnectTexture.color(UiDefaults.argb(255, 255, 255, 204));
                        mainPanelWirelessElemConnectedIconConnectTint = c21013.tint(UiDefaults.argb(255, 255, 255, 204), UiDefaults.argb(255, 255, 255, 255), true);
                    });
                });
                c2.widget("btn_arrowup", c214 -> {
                    mainPanelWirelessBtnArrowup = c214.reference();
                    c214.size(16.0, 16.0).pos(0.0, 7.0).align(Transform.Align.RIGHT, Transform.VAlign.TOP);
                    mainPanelWirelessBtnArrowupTexture = c214.texture("academy:textures/guis/button/button_arrowupb.png");
                    mainPanelWirelessBtnArrowupTexture.color(UiDefaults.argb(255, 255, 255, 204));
                    mainPanelWirelessBtnArrowupTint = c214.tint(UiDefaults.argb(255, 255, 255, 204), UiDefaults.argb(255, 255, 255, 255), true);
                });
                c2.widget("btn_arrowdown", c215 -> {
                    mainPanelWirelessBtnArrowdown = c215.reference();
                    c215.size(16.0, 16.0).align(Transform.Align.RIGHT, Transform.VAlign.BOTTOM);
                    mainPanelWirelessBtnArrowdownTexture = c215.texture("academy:textures/guis/button/button_arrowdownb.png");
                    mainPanelWirelessBtnArrowdownTexture.color(UiDefaults.argb(255, 255, 255, 204));
                    mainPanelWirelessBtnArrowdownTint = c215.tint(UiDefaults.argb(255, 255, 255, 204), UiDefaults.argb(255, 255, 255, 255), true);
                });
                c2.widget("text_connected", c216 -> {
                    mainPanelWirelessTextConnected = c216.reference();
                    c216.size(58.0, 8.0).pos(7.5, -16.62109375);
                    mainPanelWirelessTextConnectedText = c216.text("Connected");
                    mainPanelWirelessTextConnectedText.fontSize(9.0f);
                    mainPanelWirelessTextConnectedText.font("AC_Normal");
                    mainPanelWirelessTextConnectedText.color(UiDefaults.argb(255, 255, 255, 204));
                    mainPanelWirelessTextConnectedText.emit(true);
                });
                c2.widget("text_available", c217 -> {
                    mainPanelWirelessTextAvailable = c217.reference();
                    c217.size(58.0, 8.0).pos(7.5, 7.37890625);
                    mainPanelWirelessTextAvailableText = c217.text("Available");
                    mainPanelWirelessTextAvailableText.fontSize(9.0f);
                    mainPanelWirelessTextAvailableText.font("AC_Normal");
                    mainPanelWirelessTextAvailableText.color(UiDefaults.argb(255, 255, 255, 204));
                    mainPanelWirelessTextAvailableText.emit(true);
                });
            });
        });
    }
}
