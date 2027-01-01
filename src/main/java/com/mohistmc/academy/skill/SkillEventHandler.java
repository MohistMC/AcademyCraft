package com.mohistmc.academy.skill;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.advancement.AcademyAchievements;
import com.mohistmc.academy.config.ACConfig;
import com.mohistmc.academy.network.LearnSkillPacket;
import com.mohistmc.academy.network.SyncChargingStatePacket;
import com.mohistmc.academy.skill.ability.vecmanip.PlasmaCannonEffect;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.UUID;

@EventBusSubscriber(modid = AcademyCraft.MODID)
public class SkillEventHandler {

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        PlayerAbilityData data = event.getEntity().getData(AcademyAttachments.PLAYER_ABILITY);
        data.tick(); // 服务端和客户端都递减冷却


        if (event.getEntity() instanceof ServerPlayer player) {
            for (String achievement : data.drainAchievements()) {
                AcademyAchievements.trigger(player, achievement);
            }

            SkillChargingManager.ChargingState state = SkillChargingManager.getState(player.getUUID());
            if (state != null && !state.releasing) {
                Skill skill = data.getSlotSkill(data.getCurrentPresetIndex(), state.slotIndex);
                if (skill == null) {
                    SkillChargingManager.stopCharging(player.getUUID());
                    PacketDistributor.sendToPlayer(player, new SyncChargingStatePacket(-1, 0, ""));
                } else {
                    SkillEffect effect = skill.getEffect();
                    if (effect instanceof ChargingSkillEffect chargingEffect) {
                        state.ticks++;
                        if (chargingEffect.showChargingHud()) {
                            PacketDistributor.sendToPlayer(player,
                                    new SyncChargingStatePacket(state.ticks, chargingEffect.getMaxChargeTicks(), skill.getId()));
                        }

                        boolean canContinue = chargingEffect.onChargingTick(player, data, state.ticks);
                        // 1.12.2: 中途失败(如 CP 不足/目标丢失)直接 terminate，不给奖励也不进冷却
                        if (!canContinue) {
                            state.releasing = true;
                            SkillChargingManager.stopCharging(player.getUUID());
                            chargingEffect.onChargingAbort(player, data);
                            PacketDistributor.sendToPlayer(player, new SyncChargingStatePacket(-1, 0, ""));
                            data.syncTo(player);
                        } else if (state.ticks >= chargingEffect.getMaxChargeTicks()) {
                            state.releasing = true;
                            SkillChargingManager.stopCharging(player.getUUID());
                            if (state.ticks >= chargingEffect.getMinChargeTicks(data)) {
                                int prevCd = data.getCooldownTicks(skill.getId());
                                chargingEffect.onChargingRelease(player, data, state.ticks);
                                if (!data.isDevMode() && data.getCooldownTicks(skill.getId()) == prevCd
                                        && !data.isOnCooldown(skill.getId())) {
                                    int cd = chargingEffect.getCooldownTicks(data.getProficiency(skill.getId()));
                                    if (cd > 0) data.setCooldown(skill.getId(), cd);
                                }
                            } else {
                                chargingEffect.onChargingAbort(player, data);
                            }
                            PacketDistributor.sendToPlayer(player, new SyncChargingStatePacket(-1, 0, ""));
                            data.syncTo(player);
                        }
                    } else {
                        SkillChargingManager.stopCharging(player.getUUID());
                        PacketDistributor.sendToPlayer(player, new SyncChargingStatePacket(-1, 0, ""));
                    }
                }
            }

            // 1.12.2 开关型持续上下文（TickingSkillEffect，如 Flashing）：服务端逐 tick 驱动
            ActiveSkillManager.ActiveState activeState = ActiveSkillManager.getState(player.getUUID());
            if (activeState != null) {
                Skill activeSkill = data.getSlotSkill(data.getCurrentPresetIndex(), activeState.slotIndex);
                if (activeSkill == null || !activeState.skillId.equals(activeSkill.getId())
                        || !(activeSkill.getEffect() instanceof TickingSkillEffect tickingEffect)) {
                    ActiveSkillManager.stop(player.getUUID());
                    if (SkillRegistry.getEffect(activeState.skillId) instanceof TickingSkillEffect orig) {
                        orig.onSkillTerminate(player, data);
                    }
                } else {
                    activeState.ticks++;
                    boolean canContinue = tickingEffect.onSkillTick(player, data, activeState.ticks);
                    if (!canContinue) {
                        // 旧 terminate()：走 MSG_TERMINATED（含冷却）
                        ActiveSkillManager.stop(player.getUUID());
                        tickingEffect.onSkillTerminate(player, data);
                        if (!data.isDevMode() && !data.isOnCooldown(activeSkill.getId())) {
                            int cd = tickingEffect.getCooldownTicks(data.getProficiency(activeSkill.getId()));
                            if (cd > 0) data.setCooldown(activeSkill.getId(), cd);
                        }
                        PacketDistributor.sendToPlayer(player, new SyncChargingStatePacket(-1, 0, ""));
                        data.syncTo(player);
                    }
                }
            }

            player.setData(AcademyAttachments.PLAYER_ABILITY, data);
        }
    }

    /** 1.12.2 ac.ability.calc_global.damage_scale：所有玩家技能伤害统一乘算。 */
    @SubscribeEvent
    public static void onSkillDamageScale(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        if (event.getAmount() > 9999) return; // 瞬杀/反射标记不受缩放
        PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
        if (!data.hasAbility()) return;
        float scale = (float) ACConfig.Server.damageMul();
        if (Math.abs(scale - 1.0f) > 1e-6f) event.setAmount(event.getAmount() * scale);
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            LearnSkillPacket.syncToClient(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            cleanupContexts(sp);
            LearnSkillPacket.syncToClient(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            cleanupContexts(sp);
        }
    }

    /** 死亡/退出时终止持续上下文（对齐旧 ContextManager.onPlayerDeath/Logout）。 */
    private static void cleanupContexts(ServerPlayer player) {
        UUID id = player.getUUID();
        PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
        SkillChargingManager.ChargingState charging = SkillChargingManager.getState(id);
        if (charging != null) {
            Skill slotSkill = data.getSlotSkill(data.getCurrentPresetIndex(), charging.slotIndex);
            if (slotSkill != null && slotSkill.getEffect() instanceof ChargingSkillEffect c) {
                c.onChargingAbort(player, data);
            }
            SkillChargingManager.stopCharging(id);
        }
        PlasmaCannonEffect.abort(id);
        ActiveSkillManager.ActiveState state = ActiveSkillManager.getState(id);
        if (state != null) {
            ActiveSkillManager.stop(id);
            if (SkillRegistry.getEffect(state.skillId) instanceof TickingSkillEffect effect) {
                effect.onSkillTerminate(player, player.getData(AcademyAttachments.PLAYER_ABILITY));
            }
        }
    }
}
