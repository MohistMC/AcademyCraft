package com.mohistmc.academy.client.ui.layout;

import cn.lambdalib2.cgui.component.Transform;
import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiDefaults;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/media_player.xml */
@OnlyIn(Dist.CLIENT)
public final class MediaPlayerLayout implements UiLayout {

    public UiRef.WidgetRef back;
    public UiRef.TextureRef backTexture;
    public UiRef.WidgetRef backPlayTime;
    public UiRef.TextBoxRef backPlayTimeText;
    public UiRef.WidgetRef backArea;
    public UiRef.WidgetRef backScrollBar;
    public UiRef.DragBarRef backScrollBarDragBar;
    public UiRef.TextureRef backScrollBarTexture;
    public UiRef.WidgetRef backProgress;
    public UiRef.ProgressRef backProgressProgress;
    public UiRef.WidgetRef backTitle;
    public UiRef.TextBoxRef backTitleText;
    public UiRef.WidgetRef backStop;
    public UiRef.TextureRef backStopTexture;
    public UiRef.TintRef backStopTint;
    public UiRef.WidgetRef backPop;
    public UiRef.TextureRef backPopTexture;
    public UiRef.TintRef backPopTint;
    public UiRef.WidgetRef backTOne;
    public UiRef.TintRef backTOneTint;
    public UiRef.WidgetRef backTOneIcon;
    public UiRef.TextureRef backTOneIconTexture;
    public UiRef.WidgetRef backTOneTitle;
    public UiRef.TextBoxRef backTOneTitleText;
    public UiRef.WidgetRef backTOneTime;
    public UiRef.TextBoxRef backTOneTimeText;
    public UiRef.WidgetRef backTOneDesc;
    public UiRef.TextBoxRef backTOneDescText;
    public UiRef.WidgetRef backTOneBtnEditDesc;
    public UiRef.TextureRef backTOneBtnEditDescTexture;
    public UiRef.TintRef backTOneBtnEditDescTint;
    public UiRef.WidgetRef backTOneBtnEditName;
    public UiRef.TextureRef backTOneBtnEditNameTexture;
    public UiRef.TintRef backTOneBtnEditNameTint;
    public UiRef.WidgetRef backVolumeBack;
    public UiRef.TextureRef backVolumeBackTexture;
    public UiRef.WidgetRef backVolumeBar;
    public UiRef.DragBarRef backVolumeBarDragBar;
    public UiRef.TintRef backVolumeBarTint;

    @Override
    public void build(UiBuilder b) {
        b.widget("back", w -> {
            back = w.reference();
            w.size(650.0, 504.0).scale(0.32).center();
            backTexture = w.texture("academy:textures/guis/apps/media_player/back.png");
            w.widget("play_time", c1 -> {
                backPlayTime = c1.reference();
                c1.size(200.0, 30.0).pos(403.7037037037038, 126.76981481481482);
                backPlayTimeText = c1.text("01:30");
                backPlayTimeText.fontSize(30.0f);
                backPlayTimeText.align("RIGHT", "CENTER");
                backPlayTimeText.font("AC_Normal");
                backPlayTimeText.color(UiDefaults.argb(255, 255, 255, 221));
                backPlayTimeText.emit(true);
            });
            w.widget("area", c2 -> {
                backArea = c2.reference();
                c2.size(552.0, 302.0).pos(51.0, 169.0);
            });
            w.widget("scroll_bar", c3 -> {
                backScrollBar = c3.reference();
                c3.size(5.0, 55.0).pos(604.0, 169.0);
                backScrollBarDragBar = c3.dragBar(169.0, 415.0);
                backScrollBarTexture = c3.texture("minecraft:<null>");
                backScrollBarTexture.color(UiDefaults.argb(255, 255, 255, 130));
            });
            w.widget("progress", c4 -> {
                backProgress = c4.reference();
                c4.size(554.0, 6.0).pos(52.0, 120.0);
                backProgressProgress = c4.progress(0.0);
                backProgressProgress.color(UiDefaults.argb(255, 255, 255, 255));
            });
            w.widget("title", c5 -> {
                backTitle = c5.reference();
                c5.size(275.5787037037038, 30.0).pos(-50.0, 77.81148148148147).align(Transform.Align.RIGHT, Transform.VAlign.TOP);
                backTitleText = c5.text("Only My Railgun");
                backTitleText.fontSize(36.0f);
                backTitleText.align("RIGHT", "CENTER");
                backTitleText.font("AC_Normal");
                backTitleText.color(UiDefaults.argb(255, 255, 255, 153));
                backTitleText.emit(true);
            });
            w.widget("stop", c6 -> {
                backStop = c6.reference();
                c6.size(50.0, 42.0).pos(114.81481481481481, 71.79296296296297);
                backStopTexture = c6.texture("academy:textures/guis/apps/media_player/stop.png");
                backStopTexture.color(UiDefaults.argb(255, 255, 255, 200));
                backStopTint = c6.tint(UiDefaults.argb(255, 255, 255, 200), UiDefaults.argb(255, 255, 255, 255), true);
            });
            w.widget("pop", c7 -> {
                backPop = c7.reference();
                c7.size(50.0, 42.0).pos(51.85185185185185, 71.79296296296297);
                backPopTexture = c7.texture("academy:textures/guis/apps/media_player/play.png");
                backPopTexture.color(UiDefaults.argb(255, 255, 255, 200));
                backPopTint = c7.tint(UiDefaults.argb(255, 255, 255, 200), UiDefaults.argb(255, 255, 255, 255), true);
            });
            w.widget("t_one", c8 -> {
                backTOne = c8.reference();
                c8.size(554.0, 60.0).pos(49.0, 168.0).visible(false);
                backTOneTint = c8.tint(UiDefaults.argb(255, 255, 255, 20), UiDefaults.argb(255, 255, 255, 60), false);
                c8.widget("icon", c89 -> {
                    backTOneIcon = c89.reference();
                    c89.size(50.0, 50.0).pos(4.0, 5.0).doesListenKey(false);
                    backTOneIconTexture = c89.texture("liutils:textures/cgui/missing.png");
                });
                c8.widget("title", c810 -> {
                    backTOneTitle = c810.reference();
                    c810.size(300.0, 30.0).pos(65.00000000000003, 0.9999999999999716).doesListenKey(false);
                    backTOneTitleText = c810.text("Eternal Reality");
                    backTOneTitleText.fontSize(35.0f);
                    backTOneTitleText.font("AC_Normal");
                    backTOneTitleText.color(UiDefaults.argb(255, 255, 255, 187));
                    backTOneTitleText.emit(true);
                });
                c8.widget("time", c811 -> {
                    backTOneTime = c811.reference();
                    c811.size(70.0, 30.0).pos(-6.0, 0.0).align(Transform.Align.RIGHT, Transform.VAlign.CENTER).doesListenKey(false);
                    backTOneTimeText = c811.text("04:27");
                    backTOneTimeText.fontSize(28.0f);
                    backTOneTimeText.align("RIGHT", "CENTER");
                    backTOneTimeText.font("AC_Normal");
                    backTOneTimeText.color(UiDefaults.argb(255, 255, 255, 185));
                    backTOneTimeText.emit(true);
                });
                c8.widget("desc", c812 -> {
                    backTOneDesc = c812.reference();
                    c812.size(300.0, 23.0).pos(66.125, 29.0).doesListenKey(false);
                    backTOneDescText = c812.text("FripSide");
                    backTOneDescText.fontSize(27.0f);
                    backTOneDescText.font("AC_Normal");
                    backTOneDescText.color(UiDefaults.argb(255, 255, 255, 238));
                    backTOneDescText.emit(true);
                });
                c8.widget("btn_edit_desc", c813 -> {
                    backTOneBtnEditDesc = c813.reference();
                    c813.size(20.0, 20.0).pos(367.99999999999994, 35.25).visible(false);
                    backTOneBtnEditDescTexture = c813.texture("academy:textures/guis/icons/edit.png");
                    backTOneBtnEditDescTexture.color(UiDefaults.argb(255, 255, 255, 51));
                    backTOneBtnEditDescTint = c813.tint(UiDefaults.argb(255, 255, 255, 51), UiDefaults.argb(255, 255, 255, 255), true);
                });
                c8.widget("btn_edit_name", c814 -> {
                    backTOneBtnEditName = c814.reference();
                    c814.size(20.0, 20.0).pos(367.99999999999994, 7.1250000000000036).visible(false);
                    backTOneBtnEditNameTexture = c814.texture("academy:textures/guis/icons/edit.png");
                    backTOneBtnEditNameTexture.color(UiDefaults.argb(255, 255, 255, 51));
                    backTOneBtnEditNameTint = c814.tint(UiDefaults.argb(255, 255, 255, 51), UiDefaults.argb(255, 255, 255, 255), true);
                });
            });
            w.widget("volume_back", c15 -> {
                backVolumeBack = c15.reference();
                c15.size(256.0, 64.0).pos(179.6875, 77.0).scale(0.5);
                backVolumeBackTexture = c15.texture("academy:textures/guis/icons/volume_overlay.png");
            });
            w.widget("volume_bar", c16 -> {
                backVolumeBar = c16.reference();
                c16.size(9.375, 30.0).pos(186.0, 77.875);
                backVolumeBarDragBar = c16.dragBar(186.0, 298.0, "X");
                backVolumeBarTint = c16.tint(UiDefaults.argb(255, 255, 255, 153), UiDefaults.argb(255, 255, 255, 204), false);
            });
        });
    }
}
