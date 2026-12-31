package com.mohistmc.academy.skill;

import com.mohistmc.academy.world.entity.CoinEntity;
import net.minecraft.world.entity.player.Player;

/** Client-side QTE state for the Railgun coin-toss (1.12.2 Railgun.Delegate.coin). */
public final class CoinQteState {

    private static CoinEntity coin;

    private CoinQteState() {}

    /** Called each client tick to arm QTE from the server-synced coin entity. */
    public static void tick(Player player) {
        CoinEntity synced = CoinEntity.getPlayerCoin(player);
        if (synced != null && synced.isAlive() && !synced.isReturning()) {
            coin = synced;
        } else {
            coin = null;
        }
    }

    public static boolean hasRailgun(PlayerAbilityData data) {
        for (int i = 0; i < SkillPreset.SLOT_COUNT; i++) {
            if ("railgun".equals(data.getSlotSkillId(data.getCurrentPresetIndex(), i))) return true;
        }
        return false;
    }

    public static boolean hasCoin() {
        return coin != null && coin.isAlive() && !coin.isReturning();
    }

    public static double getProgress() {
        return hasCoin() ? coin.getProgress() : -1.0;
    }

    /** Cleared after one QTE key press to prevent double judging (old coin = null). */
    public static void clear() {
        coin = null;
    }
}
