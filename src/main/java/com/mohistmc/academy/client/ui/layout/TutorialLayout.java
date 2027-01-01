package com.mohistmc.academy.client.ui.layout;

import cn.lambdalib2.cgui.component.Transform;
import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiDefaults;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/tutorial.xml */
@OnlyIn(Dist.CLIENT)
public final class TutorialLayout implements UiLayout {

    public UiRef.WidgetRef frame;
    public UiRef.WidgetRef frameLeftPart;
    public UiRef.TextureRef frameLeftPartTexture;
    public UiRef.WidgetRef frameLeftPartList;
    public UiRef.WidgetRef frameRightPart;
    public UiRef.WidgetRef frameRightPartLogo1;
    public UiRef.TextureRef frameRightPartLogo1Texture;
    public UiRef.WidgetRef frameRightPartLogo0;
    public UiRef.TextureRef frameRightPartLogo0Texture;
    public UiRef.WidgetRef frameRightPartCenterPart;
    public UiRef.WidgetRef frameRightPartCenterPartText;
    public UiRef.WidgetRef frameRightPartCenterPartScroll2;
    public UiRef.TextureRef frameRightPartCenterPartScroll2Texture;
    public UiRef.DragBarRef frameRightPartCenterPartScroll2DragBar;
    public UiRef.TintRef frameRightPartCenterPartScroll2Tint;
    public UiRef.WidgetRef frameRightPartCenterPartScroll1;
    public UiRef.TextureRef frameRightPartCenterPartScroll1Texture;
    public UiRef.WidgetRef frameRightPartShowWindow;
    public UiRef.WidgetRef frameRightPartShowWindowArea;
    public UiRef.WidgetRef frameRightPartShowWindowTagArea;
    public UiRef.WidgetRef frameRightPartShowWindowBtnLeft;
    public UiRef.TextureRef frameRightPartShowWindowBtnLeftTexture;
    public UiRef.TintRef frameRightPartShowWindowBtnLeftTint;
    public UiRef.WidgetRef frameRightPartShowWindowBtnRight;
    public UiRef.TextureRef frameRightPartShowWindowBtnRightTexture;
    public UiRef.TintRef frameRightPartShowWindowBtnRightTint;
    public UiRef.WidgetRef frameRightPartRightWindow;
    public UiRef.TextureRef frameRightPartRightWindowTexture;
    public UiRef.WidgetRef frameRightPartRightWindowText;
    public UiRef.WidgetRef frameRightPartLogo3;
    public UiRef.TextureRef frameRightPartLogo3Texture;
    public UiRef.WidgetRef frameRightPartLogo2;
    public UiRef.TextureRef frameRightPartLogo2Texture;

    @Override
    public void build(UiBuilder b) {
        b.widget("frame", w -> {
            frame = w.reference();
            w.size(427.0, 240.0).center();
            w.widget("leftPart", c1 -> {
                frameLeftPart = c1.reference();
                c1.size(85.0, 220.5).pos(7.0, 0.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                frameLeftPartTexture = c1.texture("academy:textures/guis/window_tutorial_left.png");
                c1.widget("list", c12 -> {
                    frameLeftPartList = c12.reference();
                    c12.size(72.0, 207.0).pos(6.6, 7.0);
                });
            });
            w.widget("rightPart", c3 -> {
                frameRightPart = c3.reference();
                c3.size(332.0, 220.5).pos(92.0, 0.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                c3.widget("logo1", c34 -> {
                    frameRightPartLogo1 = c34.reference();
                    c34.size(899.0, 236.0).pos(0.0, 59.0).scale(0.25).center();
                    frameRightPartLogo1Texture = c34.texture("academy:textures/guis/tutorial/logo1.png");
                });
                c3.widget("logo0", c35 -> {
                    frameRightPartLogo0 = c35.reference();
                    c35.size(899.0, 548.0).pos(0.0, -32.5).scale(0.25).center();
                    frameRightPartLogo0Texture = c35.texture("academy:textures/guis/tutorial/logo0.png");
                });
                c3.widget("centerPart", c36 -> {
                    frameRightPartCenterPart = c36.reference();
                    c36.size(172.0, 220.5).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                    c36.widget("text", c367 -> {
                        frameRightPartCenterPartText = c367.reference();
                        c367.size(160.0, 210.5).pos(2.0, 0.0).align(Transform.Align.LEFT, Transform.VAlign.CENTER);
                    });
                    c36.widget("scroll_2", c368 -> {
                        frameRightPartCenterPartScroll2 = c368.reference();
                        c368.size(9.5, 53.0).pos(0.0, 2.0).align(Transform.Align.RIGHT, Transform.VAlign.TOP);
                        frameRightPartCenterPartScroll2Texture = c368.texture("academy:textures/guis/button/widget_scroll_2.png");
                        frameRightPartCenterPartScroll2Texture.color(UiDefaults.argb(255, 255, 255, 204));
                        frameRightPartCenterPartScroll2DragBar = c368.dragBar(2.0, 165.0);
                        frameRightPartCenterPartScroll2Tint = c368.tint(UiDefaults.argb(255, 255, 255, 204), UiDefaults.argb(255, 255, 255, 255), true);
                    });
                    c36.widget("scroll_1", c369 -> {
                        frameRightPartCenterPartScroll1 = c369.reference();
                        c369.size(9.5, 216.5).align(Transform.Align.RIGHT, Transform.VAlign.CENTER).doesListenKey(false);
                        frameRightPartCenterPartScroll1Texture = c369.texture("academy:textures/guis/button/widget_scroll_1.png");
                    });
                });
                c3.widget("showWindow", c310 -> {
                    frameRightPartShowWindow = c310.reference();
                    c310.size(158.5, 136.0).align(Transform.Align.RIGHT, Transform.VAlign.TOP);
                    c310.widget("area", c31011 -> {
                        frameRightPartShowWindowArea = c31011.reference();
                        c31011.size(134.0, 134.0).pos(0.0, -2.0).center();
                    });
                    c310.widget("tag_area", c31012 -> {
                        frameRightPartShowWindowTagArea = c31012.reference();
                        c31012.size(133.0, 18.0).pos(12.0, 120.75);
                    });
                    c310.widget("btn_left", c31013 -> {
                        frameRightPartShowWindowBtnLeft = c31013.reference();
                        c31013.size(30.0, 130.0).pos(5.0, 41.75).scale(0.4);
                        frameRightPartShowWindowBtnLeftTexture = c31013.texture("academy:textures/guis/button/button_left_2.png");
                        frameRightPartShowWindowBtnLeftTexture.color(UiDefaults.argb(255, 255, 255, 204));
                        frameRightPartShowWindowBtnLeftTint = c31013.tint(UiDefaults.argb(255, 255, 255, 204), UiDefaults.argb(255, 255, 255, 255), true);
                    });
                    c310.widget("btn_right", c31014 -> {
                        frameRightPartShowWindowBtnRight = c31014.reference();
                        c31014.size(30.0, 130.0).pos(140.0, 41.75).scale(0.4);
                        frameRightPartShowWindowBtnRightTexture = c31014.texture("academy:textures/guis/button/button_right_2.png");
                        frameRightPartShowWindowBtnRightTexture.color(UiDefaults.argb(255, 255, 255, 204));
                        frameRightPartShowWindowBtnRightTint = c31014.tint(UiDefaults.argb(255, 255, 255, 204), UiDefaults.argb(255, 255, 255, 255), true);
                    });
                });
                c3.widget("rightWindow", c315 -> {
                    frameRightPartRightWindow = c315.reference();
                    c315.size(158.5, 82.0).align(Transform.Align.RIGHT, Transform.VAlign.BOTTOM);
                    frameRightPartRightWindowTexture = c315.texture("academy:textures/guis/window_tutorial_left.png");
                    c315.widget("text", c31516 -> {
                        frameRightPartRightWindowText = c31516.reference();
                        c31516.size(146.0, 69.0).pos(0.0, -0.25).center();
                    });
                });
                c3.widget("logo3", c317 -> {
                    frameRightPartLogo3 = c317.reference();
                    c317.size(149.0, 149.0).pos(0.0, -36.0).scale(0.25).center();
                    frameRightPartLogo3Texture = c317.texture("academy:textures/guis/tutorial/logo3.png");
                });
                c3.widget("logo2", c318 -> {
                    frameRightPartLogo2 = c318.reference();
                    c318.size(899.0, 236.0).pos(0.0, 59.0).scale(0.25).center();
                    frameRightPartLogo2Texture = c318.texture("academy:textures/guis/tutorial/logo2.png");
                });
            });
        });
    }
}
