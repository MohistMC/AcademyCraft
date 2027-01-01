package com.mohistmc.academy.client.sound;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.network.LoopSoundPacket;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** Client-only handler for LoopSoundPacket (keeps the packet class Dist-safe). */
@OnlyIn(Dist.CLIENT)
public final class ClientLoopSounds {

    private ClientLoopSounds() {}

    public static void handle(LoopSoundPacket packet) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return;
        Object key = LoopSoundPacket.key(packet.soundPath(), packet.entityId(), packet.pos());
        if (!packet.start()) {
            ClientSoundUtils.stopLoop(key);
            return;
        }
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, packet.soundPath());
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.get(id);
        if (sound == null) sound = SoundEvent.createVariableRangeEvent(id);
        Entity entity = findEntity(level, packet.entityId());
        if (entity != null) {
            ClientSoundUtils.startLoop(key,
                    new FollowEntitySound(entity, sound, SoundSource.AMBIENT, packet.volume()));
        } else if (packet.pos().isPresent()) {
            ClientSoundUtils.startLoop(key,
                    new TileEntitySound(level, packet.pos().get(), sound, packet.volume()));
        }
    }

    private static Entity findEntity(Level level, Optional<UUID> id) {
        return id.flatMap(uuid -> level.getEntities((Entity) null, AABB.INFINITE,
                        e -> e.getUUID().equals(uuid)).stream().findFirst())
                .orElse(null);
    }
}
