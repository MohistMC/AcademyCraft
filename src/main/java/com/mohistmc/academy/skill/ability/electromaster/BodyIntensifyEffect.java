package com.mohistmc.academy.skill.ability.electromaster;

import com.mohistmc.academy.network.LoopSoundPacket;
import com.mohistmc.academy.client.effect.ElectroArcEntity;
import com.mohistmc.academy.network.IntensifyBlendPacket;
import com.mohistmc.academy.skill.ChargingSkillEffect;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.world.AcademyEntities;
import com.mohistmc.academy.world.AcademySounds;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.network.PacketDistributor;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 BodyIntensify：持续按住型。
 * 起手 consume(overload = lerp(200,120), 0) 并锁住过载；
 * 每 tick（tick<=40）消耗 cp = lerp(20,15)；tick>=100 自动终止且不给奖励；
 * 松开时若 tick>=10：概率=(tick-10)/18，时长=floor((1+rand)*tick*lerp(1.5,2.5))，
 * 等级=floor(prob)，随机打乱效果列表后按旧版索引逻辑抽选，并附加饥饿(2级, 1.25*tick)；
 * 经验 0.01，冷却 (int)lerp(900,600)。
 */
public class BodyIntensifyEffect implements ChargingSkillEffect {

    private static final int MIN_TICKS = 10;
    private static final int MAX_TICKS = 40;
    private static final int MAX_TOLERANT_TICKS = 100;

    private static final Map<UUID, ChannelState> STATES = new HashMap<>();

    private static List<MobEffectInstance> baseEffects() {
        return List.of(
                new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 0, 3),
                new MobEffectInstance(MobEffects.JUMP, 0, 1),
                new MobEffectInstance(MobEffects.REGENERATION, 0, 1),
                new MobEffectInstance(MobEffects.DAMAGE_BOOST, 0, 1),
                new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 0, 1)
        );
    }

    private static final class ChannelState {
        float exp;
        float overload;
        float consumption;
    }

    @Override
    public String getId() {
        return "body_intensify";
    }

    @Override
    public int getMinChargeTicks() {
        return MIN_TICKS;
    }

    @Override
    public int getMaxChargeTicks() {
        return MAX_TOLERANT_TICKS;
    }

    @Override
    public void onChargingStart(ServerPlayer player, PlayerAbilityData data) {
        float exp = data.getProficiency(getId());
        ChannelState state = new ChannelState();
        state.exp = exp;
        state.consumption = lerpf(20, 15, exp);

        data.consume(lerpf(200, 120, exp), 0);
        state.overload = data.getCurrentOverload();
        STATES.put(player.getUUID(), state);

        LoopSoundPacket.startOnEntity(player, "em.intensify_loop", 1.0f);
    }

    @Override
    public boolean onChargingTick(ServerPlayer player, PlayerAbilityData data, int ticks) {
        ChannelState state = STATES.get(player.getUUID());
        if (state == null) return false;

        data.keepOverload(state.overload);

        if (ticks <= MAX_TICKS && !data.consume(0, state.consumption)) {
            STATES.remove(player.getUUID());
            LoopSoundPacket.stopOnEntity(player, "em.intensify_loop");
            return false;
        }
        if (ticks >= MAX_TOLERANT_TICKS) {
            STATES.remove(player.getUUID());
            LoopSoundPacket.stopOnEntity(player, "em.intensify_loop");
            return false;
        }
        return true;
    }

    @Override
    public void onChargingRelease(ServerPlayer player, PlayerAbilityData data, int ticks) {
        STATES.remove(player.getUUID());
        LoopSoundPacket.stopOnEntity(player, "em.intensify_loop");
        if (ticks < MIN_TICKS) {
            sendBlend(player, false);
            return;
        }
        if (ticks > MAX_TICKS) {
            ticks = MAX_TICKS;
        }

        float exp = data.getProficiency(getId());
        double probability = (ticks - 10.0) / 18.0;
        int buffTime = (int) ((1.0 + player.getRandom().nextDouble()) * ticks * lerpf(1.5f, 2.5f, exp));
        int buffLevel = (int) Math.floor(probability);

        List<MobEffectInstance> effects = new ArrayList<>(baseEffects());
        Collections.shuffle(effects);

        double p = probability;
        int i = 0;
        while (p > 0) {
            double a = player.getRandom().nextDouble();
            if (a < p) {
                i += 1;
                if (i < effects.size()) {
                    MobEffectInstance template = effects.get(i);
                    int level = Math.min(buffLevel, template.getAmplifier());
                    player.addEffect(new MobEffectInstance(
                            template.getEffect(), buffTime, level,
                            template.isAmbient(), true, true));
                }
            }
            p -= 1.0;
        }

        int hungerTime = (int) (1.25f * ticks);
        player.addEffect(new MobEffectInstance(MobEffects.HUNGER, hungerTime, 2));

        if (!data.isDevMode()) {
            data.addProficiency(getId(), 0.01f);
            data.setCooldown(getId(), (int) lerpf(900, 600, exp));
        }

        AcademySounds.playSound(player, AcademySounds.EM_INTENSIFY_ACTIVATE, 0.5f, 1.0f);

        ServerLevel level = player.serverLevel();
        ElectroArcEntity arc = new ElectroArcEntity(AcademyEntities.ELECTRO_ARC.get(), level);
        arc.setPos(player.getX(), player.getY(), player.getZ());
        arc.followEntity(player);
        arc.setIntensify().setSurround(0.78, 2.34).setLife(15);
        level.addFreshEntity(arc);

        sendBlend(player, true);
    }

    @Override
    public void onChargingAbort(ServerPlayer player, PlayerAbilityData data) {
        STATES.remove(player.getUUID());
        LoopSoundPacket.stopOnEntity(player, "em.intensify_loop");
        sendBlend(player, false);
    }

    /** 1.12.2 MSG_EFFECT_END(performed)：驱动客户端 CurrentChargingHUD.startBlend(regen)。 */
    private void sendBlend(ServerPlayer player, boolean performed) {
        PacketDistributor.sendToPlayer(player, new IntensifyBlendPacket(performed));
    }

    @Override
    public void execute(ServerPlayer player, PlayerAbilityData data) {
        // 持续按住型技能
    }

    @Override
    public int getCooldownTicks(float proficiency) {
        return (int) lerpf(900, 600, proficiency);
    }
}
