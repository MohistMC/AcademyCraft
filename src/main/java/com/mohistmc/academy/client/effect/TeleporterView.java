package com.mohistmc.academy.client.effect;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.sound.ClientSoundUtils;
import com.mohistmc.academy.network.FlashingPerformPacket;
import com.mohistmc.academy.network.TpEffectPacket;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.ability.teleporter.FlashingEffect;
import com.mohistmc.academy.world.AcademyEntities;
import com.mohistmc.academy.world.AcademySounds;
import com.mohistmc.academy.world.entity.TPMarkEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import static com.mohistmc.academy.utils.MathUtils.lerpf;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * 1.12.2 传送者客户端上下文特效/音效 1:1：
 * CriticalHitEffect、TPParticleFactory 拖尾、EntityBloodSplash、GravityCancellor、Flashing 状态。
 * 由 TpEffectPacket / FlashingStatePacket 驱动。
 */
@EventBusSubscriber(modid = AcademyCraft.MODID, value = Dist.CLIENT)
public final class TeleporterView {

    private static boolean flashingActive;
    private static int gravityCancelTicks;
    private static int performingKey = -1;
    private static TPMarkEntity marking;
    private static float flashingExp;

    private TeleporterView() {
    }

    public static boolean isFlashingActive() {
        return flashingActive;
    }

    public static void onFlashingState(boolean active) {
        if (active == flashingActive) return;
        flashingActive = active;
        if (!active) {
            performingKey = -1;
            clearMark();
        } else {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null) {
                flashingExp = player.getData(AcademyAttachments.PLAYER_ABILITY).getProficiency("flashing");
            }
        }
    }

    /** 旧 Flashing.localStart：WASD 按下时生成落点标记。 */
    public static void onMovementKeyDown(int keyId) {
        if (!flashingActive || performingKey != -1) return;
        performingKey = keyId;
        startMark();
    }

    /** 旧 Flashing.localEnd：松开方向键发送 MSG_PERFORM。 */
    public static void onMovementKeyUp(int keyId) {
        if (!flashingActive || keyId != performingKey) return;
        performingKey = -1;
        clearMark();
        PacketDistributor.sendToServer(new FlashingPerformPacket(keyId));
    }

    private static void startMark() {
        clearMark();
        LocalPlayer player = Minecraft.getInstance().player;
        Minecraft mc = Minecraft.getInstance();
        if (player == null || mc.level == null || performingKey < 1) return;
        Vec3 dest = FlashingEffect.getDest(mc.level, player, flashingExp, performingKey);
        marking = TPMarkEntity.createClientMark(mc.level, AcademyEntities.TP_MARK.get(), dest);
        mc.level.addFreshEntity(marking);
    }

    private static void clearMark() {
        if (marking != null) {
            marking.discard();
            marking = null;
        }
    }

    public static void onServerEffect(TpEffectPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        RandomSource rng = mc.level.random;

        switch (packet.kind()) {
            case TpEffectPacket.TYPE_CRIT_PARTICLES -> {
                // 旧 CriticalHitEffect：5~8 个 formula 序列精灵，围绕目标表面
                int count = 5 + rng.nextInt(4);
                for (int i = 0; i < count; i++) {
                    double angle = rng.nextDouble() * Math.PI * 2;
                    double r = packet.width() * (0.5 + rng.nextDouble() * 0.2);
                    double h = rng.nextDouble() * packet.height();
                    SpriteEffectEntity e = new SpriteEffectEntity(AcademyEntities.SPRITE_EFFECT.get(), mc.level);
                    e.setPos(packet.x() + r * Math.sin(angle), packet.y() + h,
                            packet.z() + r * Math.cos(angle));
                    e.setTexture("formula/" + rng.nextInt(10) + ".png")
                            .setSize(1.0f + rng.nextFloat() * 0.7f)
                            .setColor(220, 220, 220, 150 + rng.nextInt(234))
                            .setLife(30 + rng.nextInt(6))
                            .setMotion((rng.nextDouble() - 0.5) * 0.03,
                                    (rng.nextDouble() - 0.5) * 0.03,
                                    (rng.nextDouble() - 0.5) * 0.03)
                            .setGlow(false);
                    mc.level.addFreshEntity(e);
                }
            }
            case TpEffectPacket.TYPE_TRAIL_THREATEN, TpEffectPacket.TYPE_TRAIL_SHIFT -> {
                boolean threaten = packet.kind() == TpEffectPacket.TYPE_TRAIL_THREATEN;
                ClientSoundUtils.playAt(AcademySounds.TP_TP, SoundSource.AMBIENT,
                        new Vec3(packet.x(), packet.y(), packet.z()), 0.5f, 1.0f);
                double dx = packet.destX() - packet.x();
                double dy = packet.destY() - packet.y();
                double dz = packet.destZ() - packet.z();
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (dist < 1e-4) return;
                double ux = dx / dist, uy = dy / dist, uz = dz / dist;
                double posX = packet.x(), posY = packet.y(), posZ = packet.z();
                double move = threaten ? 1 : 0.6;
                double x = move;
                while (x <= dist) {
                    posX += ux * move;
                    posY += uy * move;
                    posZ += uz * move;
                    double spread = threaten ? 0.04 : 0.1;
                    double alpha = 0.6 + rng.nextDouble() * 0.2;
                    SpriteEffectEntity e = new SpriteEffectEntity(AcademyEntities.SPRITE_EFFECT.get(), mc.level);
                    e.setPos(posX, posY, posZ);
                    e.setTexture("tp_particle.png")
                            .setSize(0.1f + rng.nextFloat() * 0.1f)
                            .setColor(255, 255, 255, (int) (alpha * 255))
                            .setLife(40)
                            .setMotion((rng.nextDouble() - 0.5) * spread,
                                    (rng.nextDouble() - 0.02) * (threaten ? 0.07 : spread),
                                    (rng.nextDouble() - 0.5) * spread)
                            .setGlow(false);
                    mc.level.addFreshEntity(e);
                    move = threaten ? 1 + rng.nextDouble() : 0.6 + rng.nextDouble() * 0.4;
                    x += move;
                }
            }
            case TpEffectPacket.TYPE_BLOOD_SPLASH -> {
                ClientSoundUtils.playAt(AcademySounds.TP_GUTS, SoundSource.AMBIENT,
                        new Vec3(packet.x(), packet.y(), packet.z()), 0.6f, 1.0f);
                int count = 4 + rng.nextInt(3);
                for (int i = 0; i < count; i++) {
                    double y = packet.y() + rng.nextDouble() * packet.height();
                    double theta = rng.nextDouble() * Math.PI * 2;
                    double r = 0.5 * packet.width() * (0.8 + rng.nextDouble() * 0.2);
                    SpriteEffectEntity e = new SpriteEffectEntity(AcademyEntities.SPRITE_EFFECT.get(), mc.level);
                    e.setPos(packet.x() + r * Math.sin(theta), y, packet.z() + r * Math.cos(theta));
                    e.setTexture("blood_splash/" + rng.nextInt(10) + ".png")
                            .setSize(0.8f + rng.nextFloat() * 0.5f)
                            .setColor(255, 255, 255, 255)
                            .setLife(10)
                            .setGlow(false);
                    mc.level.addFreshEntity(e);
                }
            }
            case TpEffectPacket.TYPE_FLASH_SOUND ->
                    ClientSoundUtils.playClient(AcademySounds.TP_TP_FLASHING, SoundSource.AMBIENT, 1.0f, 1.0f);
            case TpEffectPacket.TYPE_GRAVITY_CANCEL -> gravityCancelTicks = 40;
            case TpEffectPacket.TYPE_TP_SOUND ->
                    ClientSoundUtils.playAt(AcademySounds.TP_TP, SoundSource.AMBIENT,
                            new Vec3(packet.x(), packet.y(), packet.z()), 0.5f, 1.0f);
            default -> {
            }
        }
    }

    /** 旧 GravityCancellor：40 tick 内非飞行/非着地时每 tick motionY += 0.072。 */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (flashingActive && performingKey != -1) {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            PlayerAbilityData data = player == null ? null
                    : player.getData(AcademyAttachments.PLAYER_ABILITY);
            if (player == null || mc.level == null || data == null
                    || (!data.isDevMode() && data.getCurrentCp() < lerpf(13f, 6f, flashingExp))) {
                performingKey = -1;
                clearMark();
            } else {
                Vec3 dest = FlashingEffect.getDest(mc.level, player, flashingExp, performingKey);
                if (marking != null) {
                    marking.setPos(dest.x, dest.y, dest.z);
                } else {
                    marking = TPMarkEntity.createClientMark(mc.level, AcademyEntities.TP_MARK.get(), dest);
                    mc.level.addFreshEntity(marking);
                }
            }
        }
        if (gravityCancelTicks <= 0) return;
        gravityCancelTicks--;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && !player.getAbilities().flying && !player.onGround()) {
            player.setDeltaMovement(player.getDeltaMovement().add(0, 0.072, 0));
        }
    }
}
