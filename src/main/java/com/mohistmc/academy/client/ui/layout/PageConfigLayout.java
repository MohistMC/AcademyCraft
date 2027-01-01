package com.mohistmc.academy.client.ui.layout;

import cn.lambdalib2.cgui.component.Transform;
import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/rework/page_config.xml */
@OnlyIn(Dist.CLIENT)
public final class PageConfigLayout implements UiLayout {

    public UiRef.WidgetRef main;
    public UiRef.TextureRef mainTexture;
    public UiRef.WidgetRef mainUiInfo;
    public UiRef.TextureRef mainUiInfoTexture;
    public UiRef.WidgetRef mainPanelConfig;
    public UiRef.WidgetRef mainPanelConfigBtnArrowUp;
    public UiRef.TextureRef mainPanelConfigBtnArrowUpTexture;
    public UiRef.WidgetRef mainPanelConfigBtnArrowDown;
    public UiRef.TextureRef mainPanelConfigBtnArrowDownTexture;
    public UiRef.WidgetRef mainPanelConfigZoneElementlist;
    public UiRef.WidgetRef mainPanelDiagram;
    public UiRef.WidgetRef mainPanelDiagramZoneHistogram;
    public UiRef.WidgetRef mainPanelDiagramZoneElementlist;
    public UiRef.WidgetRef mainPanelDiagramZoneElementlistElement;
    public UiRef.WidgetRef mainPanelDiagramZoneElementlistElementElementMark;
    public UiRef.TextureRef mainPanelDiagramZoneElementlistElementElementMarkTexture;
    public UiRef.WidgetRef mainPanelDiagramZoneElementlistElementElementName;
    public UiRef.TextBoxRef mainPanelDiagramZoneElementlistElementElementNameText;

    @Override
    public void build(UiBuilder b) {
        b.widget("main", w -> {
            main = w.reference();
            w.size(176.0, 187.0).center();
            mainTexture = w.texture("academy:textures/guis/parent/parent_background.png");
            w.widget("ui_info", c1 -> {
                mainUiInfo = c1.reference();
                c1.size(176.0, 187.0).center();
                mainUiInfoTexture = c1.texture("academy:textures/guis/ui/ui_info.png");
            });
            w.widget("panel_config", c2 -> {
                mainPanelConfig = c2.reference();
                c2.size(158.0, 48.0).pos(0.0, 26.0).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                c2.widget("btn_arrow_up", c23 -> {
                    mainPanelConfigBtnArrowUp = c23.reference();
                    c23.size(16.0, 16.0).align(Transform.Align.RIGHT, Transform.VAlign.TOP);
                    mainPanelConfigBtnArrowUpTexture = c23.texture("academy:textures/guis/button/button_arrowupb.png");
                });
                c2.widget("btn_arrow_down", c24 -> {
                    mainPanelConfigBtnArrowDown = c24.reference();
                    c24.size(16.0, 16.0).align(Transform.Align.RIGHT, Transform.VAlign.BOTTOM);
                    mainPanelConfigBtnArrowDownTexture = c24.texture("academy:textures/guis/button/button_arrowdownb.png");
                });
                c2.widget("zone_elementlist", c25 -> {
                    mainPanelConfigZoneElementlist = c25.reference();
                    c25.size(142.0, 48.0);
                });
            });
            w.widget("panel_diagram", c6 -> {
                mainPanelDiagram = c6.reference();
                c6.size(158.0, 48.0).pos(0.0, 26.0).align(Transform.Align.CENTER, Transform.VAlign.TOP);
                c6.widget("zone_histogram", c67 -> {
                    mainPanelDiagramZoneHistogram = c67.reference();
                    c67.size(84.0, 60.0).pos(19.0, 90.0);
                });
                c6.widget("zone_elementlist", c68 -> {
                    mainPanelDiagramZoneElementlist = c68.reference();
                    c68.size(50.0, 90.0).pos(0.0, 60.0).align(Transform.Align.RIGHT, Transform.VAlign.TOP);
                    c68.widget("element", c689 -> {
                        mainPanelDiagramZoneElementlistElement = c689.reference();
                        c689.size(50.0, 10.0);
                        c689.widget("element_mark", c68910 -> {
                            mainPanelDiagramZoneElementlistElementElementMark = c68910.reference();
                            c68910.size(8.0, 8.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                            mainPanelDiagramZoneElementlistElementElementMarkTexture = c68910.texture("academy:textures/guis/progress/progress_blue.png");
                        });
                        c689.widget("element_name", c68911 -> {
                            mainPanelDiagramZoneElementlistElementElementName = c68911.reference();
                            c68911.size(40.0, 8.0).align(Transform.Align.RIGHT, Transform.VAlign.CENTER);
                            mainPanelDiagramZoneElementlistElementElementNameText = c68911.text("name");
                            mainPanelDiagramZoneElementlistElementElementNameText.align("CENTER", "CENTER");
                            mainPanelDiagramZoneElementlistElementElementNameText.font("AC_Normal");
                            mainPanelDiagramZoneElementlistElementElementNameText.emit(true);
                        });
                    });
                });
            });
        });
    }
}
