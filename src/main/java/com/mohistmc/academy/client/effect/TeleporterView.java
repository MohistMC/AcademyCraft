package com.mohistmc.academy.client.effect;

import cn.lambdalib2.util.Color;
import cn.lambdalib2.util.RandUtils;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.render.misc.TPParticleFactory;
import com.mohistmc.academy.client.render.particle.FormulaParticleFactory;
import com.mohistmc.academy.client.sound.ClientSoundUtils;
import com.mohistmc.academy.config.ClientSettings;
import com.mohistmc.academy.network.FlashingPerformPacket;
import com.mohistmc.academy.network.TpEffectPacket;
import com.mohistmc.academy.skill.AcademyAttachments;
import com.mohistmc.academy.skill.PlayerAbilityData;
import com.mohistmc.academy.skill.ability.teleporter.FleshRippingEffect;
import com.mohistmc.academy.skill.ability.teleporter.FlashingEffect;
import com.mohistmc.academy.skill.ability.teleporter.MarkTeleportEffect;
import com.mohistmc.academy.skill.ability.teleporter.PenetrateTeleportEffect;
import com.mohistmc.academy.skill.ability.teleporter.ShiftTpEffect;
import com.mohistmc.academy.skill.ability.teleporter.ThreateningTeleportEffect;
import com.mohistmc.academy.world.AcademyEntities;
import com.mohistmc.academy.world.AcademySounds;
import com.mohistmc.academy.world.entity.BloodSplashEffectEntity;
import com.mohistmc.academy.world.entity.MarkerEffectEntity;
import com.mohistmc.academy.world.entity.TPMarkEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

import static com.mohistmc.academy.utils.MathUtils.lerpf;

/**
 * 1.12.2 传送者客户端上下文特效/音效 1:1：
 * CriticalHitEffect、TPParticleFactory 拖尾、EntityBloodSplash、EntityMarker、
 * EntityTPMarking、GravityCancellor、Flashing 状态。
 * 由 TpEffectPacket / FlashingStatePacket / 客户端蓄力状态驱动。
 */
@EventBusSubscriber(modid = AcademyCraft.MODID, value = Dist.CLIENT)
public final class TeleporterView {

    private static final Color TT_NORMAL = new Color(0xba, 0xba, 0xba, 0xba);
    private static final Color TT_THREATENING = new Color(0xba, 0xb2, 0x23, 0x2a);
    private static final Color ST_BLOCK = new Color(139, 139, 139, 180);
    private static final Color ST_ENTITY = new Color(235, 81, 81, 180);
    private static final Color FR_DISABLED = new Color(74, 74, 74, 160);
    private static final Color FR_THREATENING = new Color(185, 25, 25, 180);

    private static boolean flashingActive;
    private static int gravityCancelTicks;
    private static int performingKey = -1;
    private static TPMarkEntity marking;
    private static float flashingExp;

    private static String chargingSkill;
    private static int previewTicks;
    private static int effTicker;
    private static float penetrateCurDist;
    private static MarkerEffectEntity blockMarker;
    private static TPMarkEntity tpMark;
    private static final List<MarkerEffectEntity> targetMarkers = new ArrayList<>();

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

    /** 蓄力技能按下（1.12.2 各 ClientContext.MSG_MADEALIVE 的本地特效初始化）。 */
    public static void onChargingStart(String skillId) {
        clearPreview();
        chargingSkill = skillId;
        previewTicks = 0;
        effTicker = 0;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;
        PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);
        switch (skillId) {
            case "threatening_teleport" -> {
                blockMarker = spawnMarker(mc, TT_NORMAL, 0.5f, 0.5f, false);
            }
            case "shift_tp" -> {
                blockMarker = spawnMarker(mc, ST_BLOCK, 1.2f, 1.2f, true);
            }
            case "flesh_ripping" -> {
                blockMarker = spawnMarker(mc, FR_DISABLED, 1.0f, 1.0f, false);
            }
            case "mark_teleport", "penetrate_teleport" -> {
                tpMark = TPMarkEntity.createClientMark(mc.level, AcademyEntities.TP_MARK.get(), player,
                        player.position());
                mc.level.addFreshEntity(tpMark);
                if ("penetrate_teleport".equals(skillId)) {
                    penetrateCurDist = PenetrateTeleportEffect.getMaxDistance(data.getProficiency(skillId));
                }
            }
            default -> {
            }
        }
    }

    /** 蓄力技能松开/中止（1.12.2 MSG_TERMINATED 的本地标记清理）。 */
    public static void onChargingStop() {
        clearPreview();
    }

    public static float getPenetrateDistance() {
        return penetrateCurDist;
    }

    /** 旧 PTContext.onPlayerUseWheel：滚轮按 1 格刻度调整穿墙距离。 */
    @SubscribeEvent
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        if (!"penetrate_teleport".equals(chargingSkill) || !ClientSettings.useMouseWheel()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        float exp = player.getData(AcademyAttachments.PLAYER_ABILITY).getProficiency("penetrate_teleport");
        penetrateCurDist = PenetrateTeleportEffect.updateDistance(penetrateCurDist, exp,
                (float) event.getScrollDeltaY());
    }

    private static MarkerEffectEntity spawnMarker(Minecraft mc, Color color, float width, float height,
                                                  boolean ignoreDepth) {
        MarkerEffectEntity marker = MarkerEffectEntity.createClientMarker(
                mc.level, AcademyEntities.TP_MARKER.get(), mc.player.position(), color, width, height, ignoreDepth);
        mc.level.addFreshEntity(marker);
        return marker;
    }

    private static void clearPreview() {
        chargingSkill = null;
        if (blockMarker != null) {
            blockMarker.discard();
            blockMarker = null;
        }
        if (tpMark != null) {
            tpMark.discard();
            tpMark = null;
        }
        for (MarkerEffectEntity e : targetMarkers) {
            e.discard();
        }
        targetMarkers.clear();
    }

    private static void startMark() {
        clearMark();
        LocalPlayer player = Minecraft.getInstance().player;
        Minecraft mc = Minecraft.getInstance();
        if (player == null || mc.level == null || performingKey < 1) return;
        Vec3 dest = FlashingEffect.getDest(mc.level, player, flashingExp, performingKey);
        marking = TPMarkEntity.createClientMark(mc.level, AcademyEntities.TP_MARK.get(), player, dest);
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
                // 旧 CriticalHitEffect：5~8 个 FormulaParticleFactory 粒子，随机方向 * 0.03
                int count = 5 + rng.nextInt(3);
                for (int i = 0; i < count; i++) {
                    double angle = rng.nextDouble() * Math.PI * 2;
                    double r = packet.width() * (0.5 + rng.nextDouble() * 0.2);
                    double h = rng.nextDouble() * packet.height();
                    Vec3 randomDir = new Vec3(rng.nextDouble() - 0.5,
                            rng.nextDouble() - 0.5, rng.nextDouble() - 0.5).normalize();
                    FormulaParticleFactory.INSTANCE.next(mc.level,
                            new Vec3(packet.x() + r * Math.sin(angle), packet.y() + h,
                                    packet.z() + r * Math.cos(angle)),
                            randomDir.scale(0.03));
                }
            }
            case TpEffectPacket.TYPE_TRAIL_THREATEN -> {
                // 旧 TTContextC.c_end：仅攻击时 tp.tp 0.5 + 粒子拖尾（步长 1~2）
                ClientSoundUtils.playAt(AcademySounds.TP_TP, SoundSource.AMBIENT,
                        new Vec3(packet.x(), packet.y(), packet.z()), 0.5f, 1.0f);
                double posX = packet.x();
                double posY = packet.y() - 0.5;
                double posZ = packet.z();
                double dx = packet.destX() + 0.5 - posX;
                double dy = packet.destY() + 0.5 - posY;
                double dz = packet.destZ() + 0.5 - posZ;
                spawnTrail(mc, posX, posY, posZ, dx, dy, dz, true);
            }
            case TpEffectPacket.TYPE_TRAIL_SHIFT -> {
                // 旧 STContextC.c_end：仅粒子拖尾（步长 0.6~1，无额外音效）
                spawnTrail(mc, packet.x(), packet.y(), packet.z(),
                        packet.destX() - packet.x(),
                        packet.destY() - packet.y(),
                        packet.destZ() - packet.z(), false);
            }
            case TpEffectPacket.TYPE_BLOOD_SPLASH -> {
                // 旧 FRContextC.c_endEffect：4~6 个 EntityBloodSplash + tp.guts 0.6
                ClientSoundUtils.playAt(AcademySounds.TP_GUTS, SoundSource.AMBIENT,
                        new Vec3(packet.x(), packet.y(), packet.z()), 0.6f, 1.0f);
                boolean isPlayer = packet.width() < 0;
                double width = Math.abs(packet.width());
                int count = 4 + rng.nextInt(3);
                for (int i = 0; i < count; i++) {
                    double y = packet.y() + rng.nextDouble() * packet.height();
                    if (isPlayer) y += 1.6; // 旧 ACRenderingHelper.getHeightFix(EntityPlayer)
                    double theta = rng.nextDouble() * Math.PI * 2;
                    double r = 0.5 * width * (0.8 + rng.nextDouble() * 0.2);
                    mc.level.addFreshEntity(BloodSplashEffectEntity.create(mc.level,
                            AcademyEntities.BLOOD_SPLASH.get(),
                            new Vec3(packet.x() + r * Math.sin(theta), y,
                                    packet.z() + r * Math.cos(theta))));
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

    private static void spawnTrail(Minecraft mc, double posX, double posY, double posZ,
                                   double dx, double dy, double dz, boolean threaten) {
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist < 1e-4) return;
        double ux = dx / dist, uy = dy / dist, uz = dz / dist;
        double move = threaten ? 1 : 0.6;
        double x = move;
        while (x <= dist) {
            posX += ux * move;
            posY += uy * move;
            posZ += uz * move;
            TPParticleFactory.INSTANCE.next(mc.level,
                    new Vec3(posX, posY, posZ),
                    new Vec3(threaten ? RandUtils.ranged(-0.02, 0.02) : RandUtils.ranged(-0.05, 0.05),
                            RandUtils.ranged(-0.02, 0.05),
                            threaten ? RandUtils.ranged(-0.02, 0.02) : RandUtils.ranged(-0.05, 0.05)));
            move = threaten ? RandUtils.ranged(1, 2) : RandUtils.ranged(0.6, 1);
            x += move;
        }
    }

    /** 1.12.2 各 ClientContext.l_tick 的落点/目标标记实时更新。 */
    private static void tickPreview(Minecraft mc, LocalPlayer player, PlayerAbilityData data) {
        if (chargingSkill == null) return;
        previewTicks++;
        String id = chargingSkill;
        float exp = data.getProficiency(id);
        switch (id) {
            case "threatening_teleport" -> {
                if (player.getMainHandItem().isEmpty()) return;
                ThreateningTeleportEffect.TraceResult res =
                        ThreateningTeleportEffect.calcDropPos(mc.level, player, exp);
                if (res.target != null) res.y -= res.target.getBbHeight();
                if (blockMarker != null) {
                    blockMarker.setPos(res.x, res.y, res.z);
                    blockMarker.setTarget(res.target);
                    blockMarker.setColor(res.target != null ? TT_THREATENING : TT_NORMAL);
                    blockMarker.setMarkSize(0.5f, 0.5f);
                }
            }
            case "shift_tp" -> {
                if (!ShiftTpEffect.isHandValid(player)) return;
                int[] dest = ShiftTpEffect.getTraceDest(mc.level, player, exp);
                if (blockMarker != null) {
                    blockMarker.setPos(dest[0] + 0.5, dest[1], dest[2] + 0.5);
                }
                if (++effTicker == 3) {
                    effTicker = 0;
                    for (MarkerEffectEntity e : targetMarkers) e.discard();
                    targetMarkers.clear();
                    for (var entity : ShiftTpEffect.getTargetsInLine(mc.level, player, exp)) {
                        MarkerEffectEntity em = MarkerEffectEntity.createTargetMarker(
                                mc.level, AcademyEntities.TP_MARKER.get(), entity, ST_ENTITY, true);
                        mc.level.addFreshEntity(em);
                        targetMarkers.add(em);
                    }
                }
            }
            case "flesh_ripping" -> {
                FleshRippingEffect.AttackTarget at = FleshRippingEffect.getAttackTarget(mc.level, player, exp);
                if (blockMarker != null) {
                    blockMarker.setPos(at.dest().x, at.dest().y, at.dest().z);
                    if (at.target() == null) {
                        blockMarker.setColor(FR_DISABLED);
                        blockMarker.setMarkSize(1.0f, 1.0f);
                    } else {
                        blockMarker.setColor(FR_THREATENING);
                        blockMarker.setMarkSize(at.target().getBbWidth() * 1.2f,
                                at.target().getBbHeight() * 1.2f);
                    }
                }
            }
            case "mark_teleport" -> {
                Vec3 dest = MarkTeleportEffect.getDest(mc.level, player, exp,
                        data.getCurrentCp(), previewTicks);
                if (tpMark != null) tpMark.updateMark(player, dest);
            }
            case "penetrate_teleport" -> {
                PenetrateTeleportEffect effect = new PenetrateTeleportEffect();
                PenetrateTeleportEffect.Dest dest = effect.getDest(mc.level, player,
                        penetrateCurDist, exp, data.getCurrentCp());
                if (tpMark != null) {
                    tpMark.available = dest.available;
                    tpMark.updateMark(player,
                            new Vec3(dest.pos.x, dest.pos.y + player.getEyeHeight(), dest.pos.z));
                }
            }
            default -> {
            }
        }
    }

    /** 旧 GravityCancellor：40 tick 内非飞行/非着地时每 tick motionY += 0.072。 */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        PlayerAbilityData data = player.getData(AcademyAttachments.PLAYER_ABILITY);

        if (flashingActive && performingKey != -1) {
            if (mc.level == null || (!data.isDevMode()
                    && data.getCurrentCp() < lerpf(13f, 6f, flashingExp))) {
                performingKey = -1;
                clearMark();
            } else {
                Vec3 dest = FlashingEffect.getDest(mc.level, player, flashingExp, performingKey);
                if (marking != null) {
                    marking.updateMark(player, dest);
                } else {
                    marking = TPMarkEntity.createClientMark(mc.level, AcademyEntities.TP_MARK.get(), player, dest);
                    mc.level.addFreshEntity(marking);
                }
            }
        }
        if (chargingSkill != null && mc.level != null) {
            tickPreview(mc, player, data);
        }
        if (gravityCancelTicks <= 0) return;
        gravityCancelTicks--;
        if (!player.getAbilities().flying && !player.onGround()) {
            player.setDeltaMovement(player.getDeltaMovement().add(0, 0.072, 0));
        }
    }
}
