package com.mohistmc.academy.skill;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import org.jetbrains.annotations.NotNull;

/** Attachment serializer delegating to the shared NBT codec used by network sync. */
public class PlayerAbilityDataCodec implements IAttachmentSerializer<CompoundTag, PlayerAbilityData> {

    public static final PlayerAbilityDataCodec INSTANCE = new PlayerAbilityDataCodec();

    @Override
    public @NotNull PlayerAbilityData read(@NotNull IAttachmentHolder holder, CompoundTag tag,
                                           HolderLookup.@NotNull Provider provider) {
        return PlayerAbilityData.fromSyncTag(tag);
    }

    @Override
    public CompoundTag write(PlayerAbilityData data, HolderLookup.@NotNull Provider provider) {
        return data.toSyncTag();
    }
}
