package com.mohistmc.academy.client;

import com.mohistmc.academy.client.gui.FreqTransmitterGui;
import com.mohistmc.academy.client.gui.SkillTreeGui;
import com.mohistmc.academy.client.gui.TutorialAppGui;
import com.mohistmc.academy.network.OpenDevGuiPacket;
import com.mohistmc.academy.world.block.DevMachineType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Client-only payload handlers, isolated from dedicated server classloading. */
@OnlyIn(Dist.CLIENT)
public final class ClientPacketHandlers {
    private ClientPacketHandlers() {}

    public static void openDevGui(OpenDevGuiPacket packet) {
        DevMachineType devType = DevMachineType.fromOrdinal(packet.typeOrdinal());
        BlockPos pos = packet.mainPos().orElse(null);
        Minecraft.getInstance().setScreen(new SkillTreeGui(false, false, devType, packet.energy(), packet.maxEnergy(), pos));
    }

    public static void openTutorialGui() {
        Minecraft.getInstance().setScreen(new TutorialAppGui());
    }

    public static void startTerminalInstall() {
        TerminalInstallProgress.start();
    }

    public static void onFreqTransmitterResponse(int requestId, boolean success, String data) {
        FreqTransmitterGui.handleResponse(requestId, success, data);
    }
}
