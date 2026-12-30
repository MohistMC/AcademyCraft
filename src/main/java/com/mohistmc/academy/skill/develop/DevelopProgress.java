package com.mohistmc.academy.skill.develop;

import com.mohistmc.academy.world.block.DevMachineType;
import net.minecraft.core.BlockPos;

/** Mutable per-player development progress (old DevelopData state). */
public final class DevelopProgress {

    public enum DevState { IDLE, DEVELOPING, FAILED, DONE }

    public String actionKey;
    public String actionArg;
    public DevMachineType devType;
    public BlockPos devPos;
    public int stim;
    public int maxStim;
    public int tickThisStim;
    public DevState state = DevState.IDLE;
    public int tickSync;

    public DevelopProgress(String actionKey, String actionArg, DevMachineType devType,
                           BlockPos devPos, int maxStim) {
        this.actionKey = actionKey;
        this.actionArg = actionArg;
        this.devType = devType;
        this.devPos = devPos;
        this.maxStim = maxStim;
        this.state = DevState.DEVELOPING;
    }

    public void reset(boolean failed) {
        actionKey = null;
        actionArg = null;
        devType = null;
        devPos = null;
        stim = 0;
        maxStim = 0;
        tickThisStim = 0;
        state = failed ? DevState.FAILED : DevState.IDLE;
        tickSync = 5;
    }

    public float getProgress() {
        if (maxStim <= 0 || state != DevState.DEVELOPING) return 0f;
        return Math.min(1f, (float) stim / maxStim + (float) tickThisStim / devType.tps / maxStim);
    }
}
