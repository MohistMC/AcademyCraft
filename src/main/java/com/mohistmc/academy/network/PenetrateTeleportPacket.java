package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.Skill;
import com.mohistmc.academy.skill.SkillChargingManager;
import com.mohistmc.academy.skill.ability.teleporter.PenetrateTeleportEffect;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 旧 PenetrateTeleport MSG_EXECUTE：客户端滚轮调距后松键，携带选定距离请求执行。
 * 与 SkillKeyUpPacket 不同：需要自定义 float 载荷，故单独成包并负责收尾蓄力状态。
 */
public record PenetrateTeleportPacket(float dist) implements CustomPacketPayload {

    public static final Type<PenetrateTeleportPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "penetrate_tp"));

    public static final StreamCodec<ByteBuf, PenetrateTeleportPacket> STREAM_CODEC =
            ByteBufCodecs.FLOAT.map(PenetrateTeleportPacket::new, PenetrateTeleportPacket::dist);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PenetrateTeleportPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);

            SkillChargingManager.ChargingState state = SkillChargingManager.getState(player.getUUID());
            if (state != null) {
                Skill skill = data.getSlotSkill(data.getCurrentPresetIndex(), state.slotIndex);
                SkillChargingManager.stopCharging(player.getUUID());
                PacketDistributor.sendToPlayer(player, new SyncChargingStatePacket(-1, 0, ""));
                if (skill != null && skill.getEffect() instanceof PenetrateTeleportEffect effect) {
                    effect.executeRelease(player, data, packet.dist());
                    data.syncTo(player);
                }
            }
        });
    }
}
