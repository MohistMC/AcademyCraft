package com.mohistmc.academy.network;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.Skill;
import com.mohistmc.academy.skill.SkillRegistry;
import com.mohistmc.academy.skill.TeleportLocation;
import com.mohistmc.academy.skill.ability.teleporter.TPSkillHelper;
import com.mohistmc.academy.world.AcademySounds;
import io.netty.buffer.ByteBuf;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/** LocationTeleport bookmark management and teleportation (old LTNetDelegate). */
public record LocTeleportActionPacket(String action, int index, String name) implements CustomPacketPayload {

    public static final String ADD = "add";
    public static final String REMOVE = "remove";
    public static final String PERFORM = "perform";

    public static final Type<LocTeleportActionPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "loc_teleport_action"));

    public static final StreamCodec<ByteBuf, LocTeleportActionPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, LocTeleportActionPacket::action,
                    ByteBufCodecs.INT, LocTeleportActionPacket::index,
                    ByteBufCodecs.STRING_UTF8, p -> p.name() == null ? "" : p.name(),
                    LocTeleportActionPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(LocTeleportActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
            Skill skill = SkillRegistry.getSkill("location_teleport");

            if (skill == null || !data.hasLearnedSkill(skill.getId())) {
                player.sendSystemMessage(Component.translatable("chat.academy.skill.not_learned", "location_teleport"));
                return;
            }
            if (!data.isAbilityActive()) {
                player.sendSystemMessage(Component.translatable("chat.academy.skill.inactive"));
                return;
            }

            switch (packet.action()) {
                case ADD -> {
                    String safe = packet.name() == null ? "" : packet.name().trim();
                    if (safe.length() > 32) safe = safe.substring(0, 32);
                    if (safe.isEmpty()) {
                        safe = Component.translatable("gui.academy.loctele.default_name",
                                data.getTeleportLocations().size() + 1).getString();
                    }
                    String dim = player.level().dimension().location().toString();
                    data.addTeleportLocation(new TeleportLocation(safe, dim,
                            player.getX(), player.getY(), player.getZ()));
                    data.syncTo(player);
                }
                case REMOVE -> {
                    data.removeTeleportLocation(packet.index());
                    data.syncTo(player);
                }
                case PERFORM -> perform(player, data, skill, packet.index());
                default -> { }
            }
        });
    }

    private static void perform(ServerPlayer player, PlayerAbilityData data, Skill skill, int index) {
        var locations = data.getTeleportLocations();
        if (index < 0 || index >= locations.size()) return;
        if (data.isOnCooldown(skill.getId())) return;

        TeleportLocation loc = locations.get(index);
        float exp = data.getProficiency(skill.getId());
        boolean crossDim = !player.level().dimension().location().toString().equals(loc.dimension());
        if (crossDim && exp <= 0.8f) {
            player.sendSystemMessage(Component.translatable("gui.academy.loctele.err_exp"));
            return;
        }

        double distance = Math.sqrt(
                (player.getX() - loc.x()) * (player.getX() - loc.x()) +
                (player.getY() - loc.y()) * (player.getY() - loc.y()) +
                (player.getZ() - loc.z()) * (player.getZ() - loc.z()));
        float dimPenalty = crossDim ? 2.0f : 1.0f;
        float cpCost = lerpf(200f, 150f, exp) * dimPenalty * (float) Math.max(8.0, Math.sqrt(Math.min(800, distance)));
        // 旧 ctx.canConsumeCP(cp)：仅校验 CP
        if (!data.isDevMode() && data.getCurrentCp() < cpCost) {
            player.sendSystemMessage(Component.translatable("gui.academy.loctele.err_cp"));
            return;
        }

        ServerLevel targetLevel = player.serverLevel();
        if (crossDim) {
            ServerLevel dest = player.server.getLevel(ResourceKey.create(Registries.DIMENSION,
                    ResourceLocation.parse(loc.dimension())));
            if (dest == null) {
                player.sendSystemMessage(Component.translatable("gui.academy.loctele.err_exp"));
                return;
            }
            targetLevel = dest;
        }

        // 旧 ctx.consume(o, cp)：先扣除再传送
        data.consume(240, cpCost);

        // 旧 teleportSelector：living 且 width²*height < 80，且排除其它玩家
        AABB area = new AABB(player.getX() - 5, player.getY() - 5, player.getZ() - 5,
                player.getX() + 5, player.getY() + 5, player.getZ() + 5);
        for (Entity e : player.serverLevel().getEntities(player, area,
                entity -> entity instanceof LivingEntity living && living.isAlive()
                        && !(entity instanceof ServerPlayer)
                        && entity.getBbWidth() * entity.getBbWidth() * entity.getBbHeight() < 80f)) {
            // 旧：先下骑再带偏移传送
            if (e.isPassenger()) {
                e.stopRiding();
            }
            double dx = e.getX() - player.getX();
            double dy = e.getY() - player.getY();
            double dz = e.getZ() - player.getZ();
            e.teleportTo(targetLevel, loc.x() + dx, loc.y() + dy, loc.z() + dz,
                    Set.of(), e.getYRot(), e.getXRot());
        }
        if (player.isPassenger()) {
            player.stopRiding();
        }
        player.teleportTo(targetLevel, loc.x(), loc.y(), loc.z(), player.getYRot(), player.getXRot());

        targetLevel.playSound(null, loc.x(), loc.y(), loc.z(),
                AcademySounds.TP_TP, SoundSource.PLAYERS, 0.5f, 1.0f);

        if (!data.isDevMode()) {
            data.addProficiency(skill.getId(), distance >= 200 ? 0.03f : 0.015f);
            data.setCooldown(skill.getId(), (int) lerpf(30, 20, exp));
        }
        TPSkillHelper.incrTPCount(player);
        data.syncTo(player);
    }
}
