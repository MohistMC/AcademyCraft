package com.mohistmc.academy.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** 1.12.2 JetEngine isLocal → capabilities.setPlayerWalkSpeed(0.07f / 0.1f). */
@OnlyIn(Dist.CLIENT)
public final class JetEngineClientHandler {

    public static final float FLIGHT_SPEED = 0.07f;
    public static final float DEFAULT_SPEED = 0.1f;

    private JetEngineClientHandler() {}

    public static void setFlying(boolean active) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        player.getAbilities().setWalkingSpeed(active ? FLIGHT_SPEED : DEFAULT_SPEED);
        player.onUpdateAbilities();
    }
}
