package com.mohistmc.academy.client.effect;

import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.gui.VecWaveHudOverlay;
import com.mohistmc.academy.client.sound.ClientSoundUtils;
import com.mohistmc.academy.network.StormWingStatePacket;
import com.mohistmc.academy.network.VmEffectPacket;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.world.AcademyEntities;
import com.mohistmc.academy.world.AcademySounds;
import com.mohistmc.academy.world.entity.BloodSprayEffectEntity;
import com.mohistmc.academy.world.entity.SmokeEffectEntity;
import cn.lambdalib2.util.RandUtils;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 矢量操控客户端视觉/音效 1:1 协调器（由 VmEffectPacket 驱动）：
 * WaveEffect、血花/血喷、方块碎屑、PlasmaBody/Tornado、StormWing 4 龙卷+尘土、
 * ParabolaEffect 抛物线预览、WaveEffectUI 全屏涟漪。
 */
@EventBusSubscriber(modid = AcademyCraft.MODID, value = Dist.CLIENT)
public final class VecManipView {

    private static boolean stormWingActive;
    private static long stormWingStartMs;
    private static TornadoVisualEntity[] wings;
    private static SimpleSoundInstance wingSound;
    private static int wingKey = -1;
    private static int wingFadeTicks = -1;

    private static boolean plasmaActive;
    private static Vec3 plasmaPos;
    private static Vec3 plasmaDest;
    private static TornadoVisualEntity plasmaTornado;
    private static PlasmaBodyEffectEntity plasmaBody;
    private static SimpleSoundInstance plasmaSound;
    private static long plasmaStartMs;

    private static ParabolaEffectEntity parabola;
    private static int accelTicks;
    private static boolean accelCanPerform;
    private static final boolean[] MOVE_WAS_DOWN = new boolean[4];

    private VecManipView() {
    }

    public static void onServerEffect(VmEffectPacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        RandomSource rng = mc.level.random;
        LocalPlayer player = mc.player;

        switch (p.kind()) {
            case VmEffectPacket.KIND_WAVE -> {
                WaveEffectEntity wave = new WaveEffectEntity(AcademyEntities.WAVE_EFFECT.get(), mc.level);
                wave.setPos(p.x(), p.y(), p.z());
                wave.setData(Math.max(1, p.extra()), p.size());
                wave.setOrientation((float) p.yaw(), (float) p.pitch());
                mc.level.addFreshEntity(wave);
            }
            case VmEffectPacket.KIND_BLOOD_SPLASH -> {
                Vec3 look = player == null ? Vec3.ZERO : player.getLookAngle();
                int count = Math.max(1, p.extra());
                for (int i = 0; i < count; i++) {
                    SpriteEffectEntity e = new SpriteEffectEntity(AcademyEntities.SPRITE_EFFECT.get(), mc.level);
                    double ox = (rng.nextDouble() - 0.5) * p.size() + look.x * 0.2;
                    double oy = rng.nextDouble() * p.size() + look.y * 0.2;
                    double oz = (rng.nextDouble() - 0.5) * p.size() + look.z * 0.2;
                    e.setPos(p.x() + ox, p.y() + oy, p.z() + oz);
                    e.setTexture("blood_splash/" + rng.nextInt(10) + ".png")
                            .setSize(1.4f + rng.nextFloat() * 0.4f)
                            .setColor(255, 255, 255, 255)
                            .setLife(10)
                            .setGlow(false);
                    mc.level.addFreshEntity(e);
                }
                // 9 方向血液飞溅（旧 BloodRetroContextC.c_perform）
                Vec3 head = new Vec3(p.x(), p.y() + p.size() * 0.6, p.z());
                float yaw = player == null ? 0 : player.getYRot() + (rng.nextFloat() * 40 - 20);
                int[] angles = {0, 30, 45, 60, 80, -30, -45, -60, -80};
                for (int angle : angles) {
                    float pitch = (angle + rng.nextFloat() * 40 - 20) * Mth.DEG_TO_RAD;
                    float yr = yaw * Mth.DEG_TO_RAD;
                    Vec3 dir = new Vec3(-Mth.sin(yr) * Mth.cos(pitch), -Mth.sin(pitch),
                            Mth.cos(yr) * Mth.cos(pitch));
                    HitResult hit = mc.level.clip(new ClipContext(head.subtract(dir.scale(0.5)),
                            head.add(dir.scale(5)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                    if (hit.getType() == HitResult.Type.BLOCK) {
                        BlockHitResult bh = (BlockHitResult) hit;
                        BlockPos bp = bh.getBlockPos();
                        int side = bh.getDirection().get3DDataValue();
                        for (int k = 0, max = 2 + rng.nextInt(2); k < max; k++) {
                            mc.level.addFreshEntity(BloodSprayEffectEntity.create(
                                    mc.level, AcademyEntities.BLOOD_SPRAY_EFFECT.get(), bp, side));
                        }
                    }
                }
            }
            case VmEffectPacket.KIND_BLOCK_CRACK -> {
                BlockPos bp = new BlockPos((int) p.x(), (int) p.y(), (int) p.z());
                BlockState bs = mc.level.getBlockState(bp);
                if (bs.isAir()) break;
                for (int i = 0, max = Math.max(1, p.extra()); i < max; i++) {
                    mc.level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, bs),
                            bp.getX() + rng.nextDouble(), bp.getY() + 1 + rng.nextDouble() * 0.5,
                            bp.getZ() + rng.nextDouble(),
                            (rng.nextDouble() - 0.5) * 0.4, 0.1 + rng.nextDouble() * 0.2,
                            (rng.nextDouble() - 0.5) * 0.4);
                }
                // 1.12.2 Groundshock：每块 50% 概率升起一团 4 帧烟雾
                if (rng.nextFloat() < 0.5f) {
                    Vec3 pos = new Vec3(bp.getX() + 0.5 + RandUtils.ranged(-0.3, 0.3),
                            bp.getY() + 1 + RandUtils.ranged(0, 0.2),
                            bp.getZ() + 0.5 + RandUtils.ranged(-0.3, 0.3));
                    Vec3 vel = new Vec3(RandUtils.ranged(-0.03, 0.03),
                            RandUtils.ranged(0.03, 0.06),
                            RandUtils.ranged(-0.03, 0.03));
                    mc.level.addFreshEntity(SmokeEffectEntity.create(
                            mc.level, AcademyEntities.SMOKE_EFFECT.get(), pos, vel));
                }
            }
            case VmEffectPacket.KIND_PLASMA_START -> {
                stopPlasma();
                plasmaActive = true;
                plasmaPos = new Vec3(p.x(), p.y(), p.z());
                plasmaDest = plasmaPos;
                plasmaStartMs = System.currentTimeMillis();
                plasmaTornado = new TornadoVisualEntity(AcademyEntities.TORNADO_VISUAL.get(), mc.level);
                plasmaTornado.configure(12, 8, 1, 0.3);
                plasmaTornado.setPos(plasmaPos.x, plasmaPos.y - 20, plasmaPos.z);
                mc.level.addFreshEntity(plasmaTornado);
                plasmaBody = new PlasmaBodyEffectEntity(AcademyEntities.PLASMA_BODY_EFFECT.get(), mc.level);
                plasmaBody.setPos(plasmaPos);
                mc.level.addFreshEntity(plasmaBody);
                plasmaSound = loopSound(AcademySounds.VM_PLASMA_CANNON, SoundSource.AMBIENT, 1.0f);
            }
            case VmEffectPacket.KIND_PLASMA_GO -> plasmaDest = new Vec3(p.x(), p.y(), p.z());
            case VmEffectPacket.KIND_PLASMA_SYNC -> {
                if (plasmaActive) plasmaPos = new Vec3(p.x(), p.y(), p.z());
            }
            case VmEffectPacket.KIND_PLASMA_END -> stopPlasma();
            case VmEffectPacket.KIND_SOUND -> {
                Holder<SoundEvent> sound = switch (p.extra()) {
                    case VmEffectPacket.SND_VEC_ACCEL -> AcademySounds.VM_VEC_ACCEL;
                    case VmEffectPacket.SND_DIRECTED_SHOCK -> AcademySounds.VM_DIRECTED_SHOCK;
                    case VmEffectPacket.SND_BLOOD_RETRO -> AcademySounds.VM_BLOOD_RETRO;
                    case VmEffectPacket.SND_GROUNDSHOCK -> AcademySounds.VM_GROUNDSHOCK;
                    case VmEffectPacket.SND_DIRECTED_BLAST -> AcademySounds.VM_DIRECTED_BLAST;
                    case VmEffectPacket.SND_PLASMA_CANNON_T -> AcademySounds.VM_PLASMA_CANNON_T;
                    case VmEffectPacket.SND_VEC_DEVIATION -> AcademySounds.VM_VEC_DEVIATION;
                    case VmEffectPacket.SND_VEC_REFLECTION -> AcademySounds.VM_VEC_REFLECTION;
                    default -> null;
                };
                if (sound != null) {
                    ClientSoundUtils.playAt(sound, SoundSource.AMBIENT,
                            new Vec3(p.x(), p.y(), p.z()),
                            p.extra() == VmEffectPacket.SND_GROUNDSHOCK ? 2.0f : 0.5f, 1.0f);
                }
            }
            case VmEffectPacket.KIND_STORM_WING -> {
                if (p.extra() != 0) startStormWing();
                else stopStormWing();
            }
            case VmEffectPacket.KIND_WAVE_UI -> VecWaveHudOverlay.setMode(p.extra());
            default -> {
            }
        }
    }

    private static SimpleSoundInstance loopSound(Holder<SoundEvent> sound, SoundSource source, float volume) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        return new SimpleSoundInstance(sound.value().getLocation(), source, volume, 1.0f,
                RandomSource.create(), true, 0, SoundInstance.Attenuation.NONE,
                player == null ? 0 : player.getX(), player == null ? 0 : player.getY(),
                player == null ? 0 : player.getZ(), false);
    }

    private static void clearStormWingEntities() {
        if (wings != null) {
            for (TornadoVisualEntity t : wings) if (t != null) t.discard();
            wings = null;
        }
        wingFadeTicks = -1;
    }

    private static void startStormWing() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || stormWingActive) return;
        clearStormWingEntities();
        stormWingActive = true;
        stormWingStartMs = System.currentTimeMillis();
        wings = new TornadoVisualEntity[4];
        for (int i = 0; i < 4; i++) {
            TornadoVisualEntity t = new TornadoVisualEntity(AcademyEntities.TORNADO_VISUAL.get(), mc.level);
            t.configure(2, 0.16, 1, 2.0);
            mc.level.addFreshEntity(t);
            wings[i] = t;
        }
        wingSound = loopSound(AcademySounds.VM_STORM_WING, SoundSource.AMBIENT, 1.0f);
        mc.getSoundManager().play(wingSound);
    }

    private static void stopStormWing() {
        stormWingActive = false;
        wingKey = -1;
        // 旧 StormWingEffect.TERMINATE_TICK=15：终止后 15 tick 淡出再回收实体
        if (wings != null && wingFadeTicks < 0) wingFadeTicks = 0;
        else if (wings == null) clearStormWingEntities();
        if (wingSound != null) {
            Minecraft.getInstance().getSoundManager().stop(wingSound);
            wingSound = null;
        }
        if (Minecraft.getInstance().level != null) {
            PacketDistributor.sendToServer(new StormWingStatePacket(false, 0, 0, 0));
        }
    }

    private static void stopPlasma() {
        plasmaActive = false;
        plasmaDest = null;
        if (plasmaTornado != null) {
            plasmaTornado.discard();
            plasmaTornado = null;
        }
        if (plasmaBody != null) {
            // 旧 PlasmaBodyEffect.onUpdate：ctx TERMINATED 后 alpha 按 dt*1 线性淡出再回收
            plasmaBody.setTerminated(true);
            plasmaBody = null;
        }
        if (plasmaSound != null) {
            Minecraft.getInstance().getSoundManager().stop(plasmaSound);
            plasmaSound = null;
        }
    }

    /** SyncChargingStatePacket 联动：vec_accel 蓄力抛物线预览。 */
    public static void onChargingState(int ticks, String skillId) {
        Minecraft mc = Minecraft.getInstance();
        if (!"vec_accel".equals(skillId)) {
            if (parabola != null) {
                parabola.discard();
                parabola = null;
            }
            return;
        }
        if (ticks < 0) {
            if (parabola != null) {
                parabola.discard();
                parabola = null;
            }
            return;
        }
        accelTicks = ticks;
        if (mc.level == null) return;
        LocalPlayer player = mc.player;
        PlayerAbilityData data = player == null ? null : player.getData(AcademyAttachments.PLAYER_ABILITY);
        float exp = data == null ? 0 : data.getProficiency("vec_accel");
        accelCanPerform = exp > 0.5f || (player != null && checkGround(player));
        if (parabola == null || parabola.isRemoved()) {
            parabola = new ParabolaEffectEntity(AcademyEntities.PARABOLA_EFFECT.get(), mc.level);
            if (player != null) parabola.setPos(player.position());
            mc.level.addFreshEntity(parabola);
        }
        parabola.setState(accelTicks, accelCanPerform);
    }

    private static boolean checkGround(LocalPlayer player) {
        Vec3 from = player.position();
        HitResult hit = player.level().clip(new ClipContext(from, from.add(0, -2, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK
                && !player.level().getBlockState(
                ((BlockHitResult) hit).getBlockPos()).isAir();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;

        if (plasmaActive && plasmaPos != null) {
            double t = (System.currentTimeMillis() - plasmaStartMs) / 1000.0;
            if (plasmaBody != null) plasmaBody.setPos(plasmaPos);
            if (plasmaTornado != null) {
                plasmaTornado.setPos(plasmaPos.x, plasmaPos.y - 20, plasmaPos.z);
                float alpha = Math.min(1f, (float) (t / 1.0)) * 0.5f;
                plasmaTornado.setAlpha(alpha);
            }
        }

        if (wingFadeTicks >= 0 && wings != null) {
            wingFadeTicks++;
            float fade = (float) Math.max(0, 1 - wingFadeTicks / 15.0);
            for (TornadoVisualEntity t : wings) t.setAlpha(0.7f * fade);
            if (wingFadeTicks > 15) clearStormWingEntities();
        }

        if (stormWingActive && wings != null) {
            float yaw = player.getYRot();
            Vec3 forward = new Vec3(-Mth.sin(yaw * Mth.DEG_TO_RAD), 0, Mth.cos(yaw * Mth.DEG_TO_RAD));
            Vec3 left = new Vec3(Mth.cos(yaw * Mth.DEG_TO_RAD), 0, Mth.sin(yaw * Mth.DEG_TO_RAD));
            PlayerAbilityData wingData = player.getData(AcademyAttachments.PLAYER_ABILITY);
            float wingExp = wingData == null ? 0 : wingData.getProficiency("storm_wing");
            float chargeMs = lerpf(70f, 30f, wingExp) * 50f;
            float alpha = (float) Math.min(1.0, (System.currentTimeMillis() - stormWingStartMs) / chargeMs) * 0.7f;
            for (int i = 0; i < 4; i++) {
                TornadoVisualEntity t = wings[i];
                t.setPos(player.getX(), player.getY() + 1.6, player.getZ());
                t.setWing(i, yaw, player.getXRot());
                t.setAlpha(alpha);
            }
            for (int i = 0; i < 12; i++) {
                double theta = mc.level.random.nextDouble() * Math.PI * 2;
                double phi = mc.level.random.nextDouble() * Math.PI * 2;
                double r = 3 + mc.level.random.nextDouble() * 5;
                double rzx = r * Math.sin(phi);
                double sx = Math.sin(theta), sz = Math.cos(theta);
                mc.level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()),
                        player.getX() + rzx * sx, player.getY() + r * Math.cos(phi), player.getZ() + rzx * sz,
                        sz * 0.7, -0.01 + mc.level.random.nextDouble() * 0.06, -sx * 0.7);
            }
            tickStormWingKeys(player, yaw, forward, left);
        }
        if (parabola != null) {
            parabola.setState(accelTicks, accelCanPerform);
        }
    }

    /** 旧 StormWing.initKeys：ACTIVE 后 WASD 捕获并同步方向到服务端。 */
    private static void tickStormWingKeys(LocalPlayer player, float yaw, Vec3 forward, Vec3 left) {
        PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
        float exp = data.getProficiency("storm_wing");
        if (System.currentTimeMillis() - stormWingStartMs < (long) lerpf(70f, 30f, exp) * 50) return;
        Minecraft mc = Minecraft.getInstance();
        KeyMapping[] keys = {
                mc.options.keyLeft, mc.options.keyRight, mc.options.keyUp, mc.options.keyDown
        };
        for (int i = 0; i < 4; i++) {
            boolean down = keys[i].isDown();
            if (down && !MOVE_WAS_DOWN[i]) {
                int keyId = i + 1;
                wingKey = keyId;
                Vec3 dir = switch (keyId) {
                    case 1 -> left;
                    case 2 -> left.scale(-1);
                    case 3 -> forward;
                    default -> forward.scale(-1);
                };
                PacketDistributor.sendToServer(new StormWingStatePacket(true, dir.x, dir.y, dir.z));
            } else if (!down && MOVE_WAS_DOWN[i] && wingKey == i + 1) {
                wingKey = -1;
                PacketDistributor.sendToServer(new StormWingStatePacket(false, 0, 0, 0));
            }
            MOVE_WAS_DOWN[i] = down;
        }
    }
}
