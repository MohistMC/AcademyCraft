package com.mohistmc.academy.client.sound;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.world.AcademySounds;
import com.mohistmc.academy.world.block.entity.ImagFusorBlockEntity;
import com.mohistmc.academy.world.block.entity.MetalFomerBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Client-only looping sound manager (1.12.2 TileEntitySound / FollowEntitySound):
 * scans the 3x3 chunks around the local player for active machine loops, prunes
 * self-stopped loops, and clears all loops on world exit.
 */
@EventBusSubscriber(modid = AcademyCraft.MODID, value = Dist.CLIENT)
public final class LoopSoundTicker {

    private static int counter = 0;

    private LoopSoundTicker() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            ClientSoundUtils.stopAllLoops();
            return;
        }
        ClientSoundUtils.pruneStoppedLoops();
        if (++counter % 4 != 0) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;

        int cx = Mth.floor(player.getX() / 16.0);
        int cz = Mth.floor(player.getZ() / 16.0);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!level.hasChunk(cx + dx, cz + dz)) continue;
                LevelChunk chunk = level.getChunk(cx + dx, cz + dz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof ImagFusorBlockEntity fusor) {
                        machineLoop(level, be.getBlockPos(), "machine.imag_fusor_work",
                                fusor.isStillWorking(), AcademySounds.MACHINE_IMAG_FUSOR_WORK.value());
                    } else if (be instanceof MetalFomerBlockEntity former) {
                        machineLoop(level, be.getBlockPos(), "machine.machine_work",
                                former.isWorkInProgress(), AcademySounds.MACHINE_MACHINE_WORK.value());
                    }
                }
            }
        }
    }

    private static void machineLoop(Level level, BlockPos pos, String soundPath,
                                    boolean active, SoundEvent sound) {
        String key = soundPath + ":" + pos;
        if (!active) {
            ClientSoundUtils.stopLoop(key);
        } else if (!ClientSoundUtils.hasLoop(key)) {
            ClientSoundUtils.startLoop(key, new TileEntitySound(level, pos, sound, 0.6f));
        }
    }
}
