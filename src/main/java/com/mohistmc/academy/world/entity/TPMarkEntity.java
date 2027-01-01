package com.mohistmc.academy.world.entity;

import cn.lambdalib2.render.legacy.SimpleModelBiped;
import cn.lambdalib2.util.RandUtils;
import com.mohistmc.academy.AcademyCraft;
import com.mohistmc.academy.client.render.ACEffect;
import com.mohistmc.academy.client.render.ACRenderTypes;
import com.mohistmc.academy.client.render.EffectDrawCtx;
import com.mohistmc.academy.client.render.EffectDrawers;
import com.mohistmc.academy.client.render.misc.TPParticleFactory;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * 1.12.2 EntityTPMarking / MarkRender 1:1：客户端落点人形预览。
 * 7 帧 tp_mark/0..6 每 2.5 tick 切换，不可达时红色调制 (1,0.2,0.2,1)，
 * 可用时每 tick 40% 概率生成 TPParticleFactory 拖尾粒子，关闭深度测试与光照。
 */
public class TPMarkEntity extends Entity implements ACEffect {

    private static final ResourceLocation[] TP_MARK_TEXTURES = new ResourceLocation[7];
    private static final SimpleModelBiped MODEL = new SimpleModelBiped();

    static {
        for (int i = 0; i < TP_MARK_TEXTURES.length; i++) {
            TP_MARK_TEXTURES[i] = ResourceLocation.fromNamespaceAndPath(
                    AcademyCraft.MODID, "textures/effects/tp_mark/" + i + ".png");
        }
    }

    public boolean available = true;
    private Player player;
    private boolean firstUpdated;

    public TPMarkEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    /** 旧 new EntityTPMarking(player)：客户端实体，初始位置为玩家位置。 */
    public static TPMarkEntity createClientMark(Level level, EntityType<TPMarkEntity> type, Player player) {
        TPMarkEntity mark = new TPMarkEntity(type, level);
        mark.player = player;
        mark.setPos(player.getX(), player.getY(), player.getZ());
        mark.setYRot(player.getYRot());
        mark.setXRot(player.getXRot());
        return mark;
    }

    public static TPMarkEntity createClientMark(Level level, EntityType<TPMarkEntity> type,
                                                Player player, Vec3 pos) {
        TPMarkEntity mark = createClientMark(level, type, player);
        mark.setPos(pos.x, pos.y, pos.z);
        return mark;
    }

    public static TPMarkEntity createClientMark(Level level, EntityType<TPMarkEntity> type, Vec3 pos) {
        TPMarkEntity mark = new TPMarkEntity(type, level);
        mark.setPos(pos.x, pos.y, pos.z);
        return mark;
    }

    public void updateMark(Player player, Vec3 pos) {
        this.player = player;
        this.setPos(pos.x, pos.y, pos.z);
        this.setYRot(player.getYRot());
        this.setXRot(player.getXRot());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        firstUpdated = true;
        if (player != null) {
            setXRot(player.getXRot());
            setYRot(player.getYRot());
        }
        if (available && level().isClientSide() && level().random.nextDouble() < 0.4) {
            TPParticleFactory.INSTANCE.next(level(),
                    new Vec3(getX() + RandUtils.ranged(-1, 1),
                            getY() + RandUtils.ranged(0.2, 1.6) - 1.6,
                            getZ() + RandUtils.ranged(-1, 1)),
                    new Vec3(RandUtils.ranged(-0.03, 0.03),
                            RandUtils.ranged(0, 0.05),
                            RandUtils.ranged(-0.03, 0.03)));
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double dist) {
        return true;
    }

    @Override
    public boolean effectExpired(double now) {
        return isRemoved();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    /** Client-only effect drawer registration, initialized by EffectDrawerInit. */
    public static final class DrawerRegistration {
        static {
            EffectDrawers.register(TPMarkEntity.class, (ent, ctx) ->
                    Renderer.draw((TPMarkEntity) ent, ctx));
        }
        public static void init() {}
    }

    public static class Renderer extends EntityRenderer<TPMarkEntity> {

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        public static void draw(TPMarkEntity mark, EffectDrawCtx ctx) {
            if (!mark.firstUpdated) return;
            int texID = (int) ((mark.tickCount / 2.5) % TP_MARK_TEXTURES.length);
            VertexConsumer vc = ctx.buffers().getBuffer(ACRenderTypes.tpMark(TP_MARK_TEXTURES[texID]));
            ctx.pose().pushPose();
            ctx.pose().mulPose(new Quaternionf().rotationY((float) Math.toRadians(-mark.getYRot())));
            ctx.pose().scale(-1, -1, 1);
            if (!mark.available) {
                MODEL.draw(ctx.pose(), vc, 1f, 0.2f, 0.2f, 1f, 0xF000F0);
            } else {
                MODEL.draw(ctx.pose(), vc, 1f, 1f, 1f, 1f, 0xF000F0);
            }
            ctx.pose().popPose();
        }

        @Override
        public void render(TPMarkEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        }

        @Override
        public ResourceLocation getTextureLocation(TPMarkEntity entity) {
            return TP_MARK_TEXTURES[0];
        }
    }
}
