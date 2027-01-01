package com.mohistmc.academy.client.ui.layout;

import cn.lambdalib2.cgui.component.Transform;
import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiDefaults;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/rework/page_developer.xml */
@OnlyIn(Dist.CLIENT)
public final class PageDeveloperLayout implements UiLayout {

    public UiRef.WidgetRef main;
    public UiRef.WidgetRef mainParentRight;
    public UiRef.TextureRef mainParentRightTexture;
    public UiRef.WidgetRef mainParentRightUiRight;
    public UiRef.TextureRef mainParentRightUiRightTexture;
    public UiRef.WidgetRef mainParentRightArea;
    public UiRef.WidgetRef mainParentLeft;
    public UiRef.TextureRef mainParentLeftTexture;
    public UiRef.WidgetRef mainParentLeftUiLeft;
    public UiRef.TextureRef mainParentLeftUiLeftTexture;
    public UiRef.WidgetRef mainParentLeftPanelAbility;
    public UiRef.WidgetRef mainParentLeftPanelAbilityLogoAbility;
    public UiRef.TextureRef mainParentLeftPanelAbilityLogoAbilityTexture;
    public UiRef.WidgetRef mainParentLeftPanelAbilityTextAbilityname;
    public UiRef.TextBoxRef mainParentLeftPanelAbilityTextAbilitynameText;
    public UiRef.WidgetRef mainParentLeftPanelAbilityTextExp;
    public UiRef.TextBoxRef mainParentLeftPanelAbilityTextExpText;
    public UiRef.WidgetRef mainParentLeftPanelAbilityLogoProgressBack;
    public UiRef.ProgressRef mainParentLeftPanelAbilityLogoProgressBackProgress;
    public UiRef.WidgetRef mainParentLeftPanelAbilityLogoProgress;
    public UiRef.ProgressRef mainParentLeftPanelAbilityLogoProgressProgress;
    public UiRef.WidgetRef mainParentLeftPanelAbilityTextLevel;
    public UiRef.TextBoxRef mainParentLeftPanelAbilityTextLevelText;
    public UiRef.WidgetRef mainParentLeftPanelAbilityBtnUpgrade;
    public UiRef.TextureRef mainParentLeftPanelAbilityBtnUpgradeTexture;
    public UiRef.TintRef mainParentLeftPanelAbilityBtnUpgradeTint;
    public UiRef.WidgetRef mainParentLeftPanelMachine;
    public UiRef.TextureRef mainParentLeftPanelMachineTexture;
    public UiRef.WidgetRef mainParentLeftPanelMachineTextWireless;
    public UiRef.TextBoxRef mainParentLeftPanelMachineTextWirelessText;
    public UiRef.WidgetRef mainParentLeftPanelMachineTextPower;
    public UiRef.TextBoxRef mainParentLeftPanelMachineTextPowerText;
    public UiRef.WidgetRef mainParentLeftPanelMachineButtonWireless;
    public UiRef.TextureRef mainParentLeftPanelMachineButtonWirelessTexture;
    public UiRef.TintRef mainParentLeftPanelMachineButtonWirelessTint;
    public UiRef.WidgetRef mainParentLeftPanelMachineButtonWirelessTextNodename;
    public UiRef.TextBoxRef mainParentLeftPanelMachineButtonWirelessTextNodenameText;
    public UiRef.WidgetRef mainParentLeftPanelMachineButtonWirelessLogoNode;
    public UiRef.TextureRef mainParentLeftPanelMachineButtonWirelessLogoNodeTexture;
    public UiRef.WidgetRef mainParentLeftPanelMachineTextSyncrate;
    public UiRef.TextBoxRef mainParentLeftPanelMachineTextSyncrateText;
    public UiRef.WidgetRef mainParentLeftPanelMachineProgressPower;
    public UiRef.ProgressRef mainParentLeftPanelMachineProgressPowerProgress;
    public UiRef.WidgetRef mainParentLeftPanelMachineProgressSyncrate;
    public UiRef.ProgressRef mainParentLeftPanelMachineProgressSyncrateProgress;

    @Override
    public void build(UiBuilder b) {
        b.widget("main", w -> {
            main = w.reference();
            w.size(400.0, 187.0).center();
            w.widget("parent_right", c1 -> {
                mainParentRight = c1.reference();
                c1.size(278.0, 187.0).pos(-4.0, 0.0).align(Transform.Align.RIGHT, Transform.VAlign.CENTER);
                mainParentRightTexture = c1.texture("academy:textures/guis/parent/parent_background_developerright.png");
                c1.widget("ui_right", c12 -> {
                    mainParentRightUiRight = c12.reference();
                    c12.size(278.0, 187.0).align(Transform.Align.RIGHT, Transform.VAlign.CENTER);
                    mainParentRightUiRightTexture = c12.texture("academy:textures/guis/ui/ui_developerright.png");
                });
                c1.widget("area", c13 -> {
                    mainParentRightArea = c13.reference();
                    c13.size(257.0, 139.0).pos(10.0, 18.0);
                });
            });
            w.widget("parent_left", c4 -> {
                mainParentLeft = c4.reference();
                c4.size(108.5, 187.0).pos(4.0, 0.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                mainParentLeftTexture = c4.texture("academy:textures/guis/parent/parent_background_developerleft.png");
                c4.widget("ui_left", c45 -> {
                    mainParentLeftUiLeft = c45.reference();
                    c45.size(108.5, 187.0).align(Transform.Align.RIGHT, Transform.VAlign.CENTER);
                    mainParentLeftUiLeftTexture = c45.texture("academy:textures/guis/ui/ui_developerleft.png");
                });
                c4.widget("panel_ability", c46 -> {
                    mainParentLeftPanelAbility = c46.reference();
                    c46.size(104.0, 32.0).pos(2.0, -10.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                    c46.widget("logo_ability", c467 -> {
                        mainParentLeftPanelAbilityLogoAbility = c467.reference();
                        c467.size(32.0, 32.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                        mainParentLeftPanelAbilityLogoAbilityTexture = c467.texture("academy:textures/guis/icons/icon_electromaster.png");
                    });
                    c46.widget("text_abilityname", c468 -> {
                        mainParentLeftPanelAbilityTextAbilityname = c468.reference();
                        c468.size(70.0, 12.0).pos(14.0, -8.0).center();
                        mainParentLeftPanelAbilityTextAbilitynameText = c468.text("Electromaster");
                        mainParentLeftPanelAbilityTextAbilitynameText.fontSize(13.0f);
                        mainParentLeftPanelAbilityTextAbilitynameText.font("AC_Normal");
                        mainParentLeftPanelAbilityTextAbilitynameText.emit(true);
                    });
                    c46.widget("text_exp", c469 -> {
                        mainParentLeftPanelAbilityTextExp = c469.reference();
                        c469.size(42.0, 10.0).pos(30.0, 15.5);
                        mainParentLeftPanelAbilityTextExpText = c469.text("EXP 30%");
                        mainParentLeftPanelAbilityTextExpText.fontSize(8.0f);
                        mainParentLeftPanelAbilityTextExpText.font("AC_Normal");
                        mainParentLeftPanelAbilityTextExpText.emit(true);
                    });
                    c46.widget("logo_progress_back", c4610 -> {
                        mainParentLeftPanelAbilityLogoProgressBack = c4610.reference();
                        c4610.size(70.0, 1.5).pos(31.0, -2.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                        mainParentLeftPanelAbilityLogoProgressBackProgress = c4610.progress(1.0);
                        mainParentLeftPanelAbilityLogoProgressBackProgress.color(UiDefaults.argb(102, 102, 102, 76));
                    });
                    c46.widget("logo_progress", c4611 -> {
                        mainParentLeftPanelAbilityLogoProgress = c4611.reference();
                        c4611.size(70.0, 1.5).pos(31.0, -2.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                        mainParentLeftPanelAbilityLogoProgressProgress = c4611.progress(0.5);
                        mainParentLeftPanelAbilityLogoProgressProgress.color(UiDefaults.argb(255, 255, 255, 255));
                    });
                    c46.widget("text_level", c4612 -> {
                        mainParentLeftPanelAbilityTextLevel = c4612.reference();
                        c4612.size(41.15625, 12.0).pos(27.84375, 6.0).center().doesListenKey(false);
                        mainParentLeftPanelAbilityTextLevelText = c4612.text("Level 5");
                        mainParentLeftPanelAbilityTextLevelText.fontSize(9.0f);
                        mainParentLeftPanelAbilityTextLevelText.align("RIGHT", "CENTER");
                        mainParentLeftPanelAbilityTextLevelText.font("AC_Normal");
                        mainParentLeftPanelAbilityTextLevelText.color(UiDefaults.argb(17, 119, 214, 255));
                        mainParentLeftPanelAbilityTextLevelText.emit(true);
                    });
                    c46.widget("btn_upgrade", c4613 -> {
                        mainParentLeftPanelAbilityBtnUpgrade = c4613.reference();
                        c4613.size(186.01398601398603, 59.52447552447553).pos(60.0, 14.5).scale(0.26).visible(false);
                        mainParentLeftPanelAbilityBtnUpgradeTexture = c4613.texture("academy:textures/guis/button/button_learn.png");
                        mainParentLeftPanelAbilityBtnUpgradeTexture.color(UiDefaults.argb(255, 255, 255, 178));
                        mainParentLeftPanelAbilityBtnUpgradeTint = c4613.tint(UiDefaults.argb(255, 255, 255, 178), UiDefaults.argb(255, 255, 255, 255), true);
                    });
                });
                c4.widget("panel_machine", c414 -> {
                    mainParentLeftPanelMachine = c414.reference();
                    c414.size(108.5, 187.0).doesListenKey(false);
                    mainParentLeftPanelMachineTexture = c414.texture("academy:textures/guis/parent/parent_background_developermachine.png");
                    c414.widget("text_wireless", c41415 -> {
                        mainParentLeftPanelMachineTextWireless = c41415.reference();
                        c41415.size(100.0, 12.0).pos(0.0, 17.0).center();
                        mainParentLeftPanelMachineTextWirelessText = c41415.text("Current Node:");
                        mainParentLeftPanelMachineTextWirelessText.fontSize(12.0f);
                        mainParentLeftPanelMachineTextWirelessText.font("AC_Normal");
                        mainParentLeftPanelMachineTextWirelessText.emit(true);
                    });
                    c414.widget("text_power", c41416 -> {
                        mainParentLeftPanelMachineTextPower = c41416.reference();
                        c41416.size(100.0, 12.0).pos(0.0, 43.0).center();
                        mainParentLeftPanelMachineTextPowerText = c41416.text("Power:");
                        mainParentLeftPanelMachineTextPowerText.fontSize(12.0f);
                        mainParentLeftPanelMachineTextPowerText.font("AC_Normal");
                        mainParentLeftPanelMachineTextPowerText.emit(true);
                    });
                    c414.widget("button_wireless", c41417 -> {
                        mainParentLeftPanelMachineButtonWireless = c41417.reference();
                        c41417.size(100.0, 16.0).pos(0.0, 29.0).center();
                        mainParentLeftPanelMachineButtonWirelessTexture = c41417.texture("academy:textures/guis/element/element_background300x32.png");
                        mainParentLeftPanelMachineButtonWirelessTexture.color(UiDefaults.argb(255, 255, 255, 178));
                        mainParentLeftPanelMachineButtonWirelessTint = c41417.tint(UiDefaults.argb(255, 255, 255, 178), UiDefaults.argb(255, 255, 255, 255), true);
                        c41417.widget("text_nodename", c4141718 -> {
                            mainParentLeftPanelMachineButtonWirelessTextNodename = c4141718.reference();
                            c4141718.size(70.0, 12.0).pos(11.0, 0.0).center().doesListenKey(false);
                            mainParentLeftPanelMachineButtonWirelessTextNodenameText = c4141718.text("NodeName");
                            mainParentLeftPanelMachineButtonWirelessTextNodenameText.fontSize(12.0f);
                            mainParentLeftPanelMachineButtonWirelessTextNodenameText.font("AC_Normal");
                            mainParentLeftPanelMachineButtonWirelessTextNodenameText.emit(true);
                        });
                        c41417.widget("logo_node", c4141719 -> {
                            mainParentLeftPanelMachineButtonWirelessLogoNode = c4141719.reference();
                            c4141719.size(12.0, 12.0).pos(-37.0, 0.0).center().doesListenKey(false);
                            mainParentLeftPanelMachineButtonWirelessLogoNodeTexture = c4141719.texture("academy:textures/guis/icons/icon_node.png");
                        });
                    });
                    c414.widget("text_syncrate", c41420 -> {
                        mainParentLeftPanelMachineTextSyncrate = c41420.reference();
                        c41420.size(100.0, 12.0).pos(0.0, 66.0).center();
                        mainParentLeftPanelMachineTextSyncrateText = c41420.text("Sync Rate:");
                        mainParentLeftPanelMachineTextSyncrateText.fontSize(12.0f);
                        mainParentLeftPanelMachineTextSyncrateText.font("AC_Normal");
                        mainParentLeftPanelMachineTextSyncrateText.emit(true);
                    });
                    c414.widget("progress_power", c41421 -> {
                        mainParentLeftPanelMachineProgressPower = c41421.reference();
                        c41421.size(97.0, 8.0).pos(0.0, 55.5).center();
                        mainParentLeftPanelMachineProgressPowerProgress = c41421.progress(0.5);
                        mainParentLeftPanelMachineProgressPowerProgress.color(UiDefaults.argb(252, 197, 50, 255));
                    });
                    c414.widget("progress_syncrate", c41422 -> {
                        mainParentLeftPanelMachineProgressSyncrate = c41422.reference();
                        c41422.size(97.0, 8.0).pos(0.0, 77.5).center();
                        mainParentLeftPanelMachineProgressSyncrateProgress = c41422.progress(0.6);
                        mainParentLeftPanelMachineProgressSyncrateProgress.color(UiDefaults.argb(50, 164, 252, 255));
                    });
                });
            });
        });
    }
}
