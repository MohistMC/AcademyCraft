package cn.lambdalib2.util;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;

import java.util.function.BooleanSupplier;

/** 1.12.2 GameTimer：暂停与额外冻结时不推进的毫秒时钟。 */
public final class GameTimer {

    private static double pausableSeconds = 0.0;
    private static long lastMillis = -1L;
    private static double pendingSkip = 0.0;

    public static BooleanSupplier extraFreeze = () -> false;

    private GameTimer() {}

    public static double getAbsTime() {
        return Util.getMillis() / 1000.0;
    }

    public static double getTime() {
        return getAbsTime();
    }

    public static double getPausableTime() {
        long now = Util.getMillis();
        if (lastMillis < 0L) lastMillis = now;
        double dt = (now - lastMillis) / 1000.0;
        lastMillis = now;

        if (!Minecraft.getInstance().isPaused()) {
            if (extraFreeze.getAsBoolean()) {
                pendingSkip += dt;
            } else {
                pausableSeconds += dt + pendingSkip;
                pendingSkip = 0.0;
            }
        }
        return pausableSeconds;
    }
}
