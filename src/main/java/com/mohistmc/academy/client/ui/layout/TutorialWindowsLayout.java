package com.mohistmc.academy.client.ui.layout;

import com.mohistmc.academy.client.ui.UiBuilder;
import com.mohistmc.academy.client.ui.UiDefaults;
import com.mohistmc.academy.client.ui.UiLayout;
import com.mohistmc.academy.client.ui.UiRef;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Generated from 1.12.2 CGUI XML: src/main/resources/assets/academy/guis/tutorial_windows.xml */
@OnlyIn(Dist.CLIENT)
public final class TutorialWindowsLayout implements UiLayout {

    public UiRef.WidgetRef imagFusor;
    public UiRef.TextureRef imagFusorTexture;
    public UiRef.WidgetRef imagFusorAmount;
    public UiRef.TextBoxRef imagFusorAmountText;
    public UiRef.WidgetRef imagFusorProgress;
    public UiRef.ProgressRef imagFusorProgressProgress;
    public UiRef.WidgetRef imagFusorSlotOut;
    public UiRef.WidgetRef imagFusorSlotIn;
    public UiRef.WidgetRef metalFormer;
    public UiRef.TextureRef metalFormerTexture;
    public UiRef.WidgetRef metalFormerProgress;
    public UiRef.ProgressRef metalFormerProgressProgress;
    public UiRef.WidgetRef metalFormerSlotOut;
    public UiRef.WidgetRef metalFormerMode;
    public UiRef.TextureRef metalFormerModeTexture;
    public UiRef.WidgetRef metalFormerSlotIn;
    public UiRef.WidgetRef smelting;
    public UiRef.TextureRef smeltingTexture;
    public UiRef.WidgetRef smeltingSlotIn;
    public UiRef.WidgetRef smeltingSlotOut;

    @Override
    public void build(UiBuilder b) {
        b.widget("ImagFusor", w -> {
            imagFusor = w.reference();
            w.size(196.0, 128.0).scale(0.6).center();
            imagFusorTexture = w.texture("academy:textures/guis/tutorial_fusor.png");
            w.widget("amount", c1 -> {
                imagFusorAmount = c1.reference();
                c1.size(52.0, 15.0).pos(81.0, 14.5);
                imagFusorAmountText = c1.text("2333");
                imagFusorAmountText.fontSize(14.0f);
                imagFusorAmountText.align("CENTER", "CENTER");
                imagFusorAmountText.font("AC_Normal");
                imagFusorAmountText.emit(true);
            });
            w.widget("progress", c2 -> {
                imagFusorProgress = c2.reference();
                c2.size(66.0, 18.0).pos(66.0, 68.5);
                imagFusorProgressProgress = c2.progress(0.006720470525085065);
                imagFusorProgressProgress.color(UiDefaults.argb(255, 255, 255, 255));
                imagFusorProgressProgress.illustrating(true);
            });
            w.widget("slot_out", c3 -> {
                imagFusorSlotOut = c3.reference();
                c3.size(32.0, 31.0).pos(147.0, 62.5);
            });
            w.widget("slot_in", c4 -> {
                imagFusorSlotIn = c4.reference();
                c4.size(32.0, 31.0).pos(19.0, 62.5);
            });
        });
        b.widget("MetalFormer", w -> {
            metalFormer = w.reference();
            w.size(192.0, 192.0).scale(0.5).center();
            metalFormerTexture = w.texture("academy:textures/guis/tutorial_metalformer.png");
            w.widget("progress", c1 -> {
                metalFormerProgress = c1.reference();
                c1.size(36.66666666666667, 23.333333333333336).pos(77.66666666666666, 83.5);
                metalFormerProgressProgress = c1.progress(0.006720470525085065);
                metalFormerProgressProgress.color(UiDefaults.argb(255, 255, 255, 255));
                metalFormerProgressProgress.illustrating(true);
            });
            w.widget("slot_out", c2 -> {
                metalFormerSlotOut = c2.reference();
                c2.size(25.0, 25.0).pos(155.33333333333326, 88.5);
            });
            w.widget("mode", c3 -> {
                metalFormerMode = c3.reference();
                c3.size(25.0, 25.0).pos(82.66666666666666, 22.70000000000001);
                metalFormerModeTexture = c3.texture("lambdalib:textures/cgui/missing.png");
            });
            w.widget("slot_in", c4 -> {
                metalFormerSlotIn = c4.reference();
                c4.size(25.0, 25.0).pos(11.333333333333314, 88.5);
            });
        });
        b.widget("Smelting", w -> {
            smelting = w.reference();
            w.size(192.0, 128.0).scale(0.6).center();
            smeltingTexture = w.texture("academy:textures/guis/tutorial_smelting.png");
            w.widget("slot_in", c1 -> {
                smeltingSlotIn = c1.reference();
                c1.size(32.0, 32.0).pos(30.0, 43.16666666666668);
            });
            w.widget("slot_out", c2 -> {
                smeltingSlotOut = c2.reference();
                c2.size(32.0, 32.0).pos(123.33333333333329, 43.16666666666668);
            });
        });
    }
}
