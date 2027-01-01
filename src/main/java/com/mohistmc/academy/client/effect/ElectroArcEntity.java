package com.mohistmc.academy.client.effect;

import cn.lambdalib2.util.ViewOptimize;
import com.mohistmc.academy.client.render.ACEffect;
import com.mohistmc.academy.client.render.EffectDrawCtx;
import com.mohistmc.academy.client.render.EffectDrawers;

import com.mohistmc.academy.AcademyCraft;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * 电弧特效实体 —— 1.12.2 EntityArc / EntitySurroundArc / EntityIntensifyEffect 的统一移植。
 * 渲染采用旧 ArcFactory 的带纹理电弧带（textures/effects/arc/line_segment.png）。
 */
public class ElectroArcEntity extends Entity implements ACEffect, ViewOptimize.IAssociatePlayer {

    private static final ResourceLocation ARC_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(AcademyCraft.MODID, "textures/effects/arc/line_segment.png");

    public static final int MODE_BEAM = 0;
    public static final int MODE_SURROUND = 1;

    private static final int SURROUND_INTENSIFY = 3;

    private static final EntityDataAccessor<Integer> DATA_MODE =
            SynchedEntityData.defineId(ElectroArcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STYLE =
            SynchedEntityData.defineId(ElectroArcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_BEAM_LENGTH =
            SynchedEntityData.defineId(ElectroArcEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_LENGTH_FIXED =
            SynchedEntityData.defineId(ElectroArcEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_LIFE =
            SynchedEntityData.defineId(ElectroArcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_TEX_WIGGLE =
            SynchedEntityData.defineId(ElectroArcEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_SHOW_WIGGLE =
            SynchedEntityData.defineId(ElectroArcEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HIDE_WIGGLE =
            SynchedEntityData.defineId(ElectroArcEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_DRAW_ENABLED =
            SynchedEntityData.defineId(ElectroArcEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_SURROUND_WIDTH =
            SynchedEntityData.defineId(ElectroArcEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_SURROUND_HEIGHT =
            SynchedEntityData.defineId(ElectroArcEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_TARGET_ID =
            SynchedEntityData.defineId(ElectroArcEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_VIEW_YAW =
            SynchedEntityData.defineId(ElectroArcEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_VIEW_PITCH =
            SynchedEntityData.defineId(ElectroArcEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER =
            SynchedEntityData.defineId(ElectroArcEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    // 旧 EntityIntensifyEffect 的定时电弧组 (afterTick -> height)
    private static final int[] INTENSIFY_TICKS = {0, 1, 3, 4, 6, 7, 8};
    private static final double[] INTENSIFY_HEIGHTS = {2.0, 1.8, 1.5, 1.0, 0.5, 0.0, -0.1};

    // ==================== Client-only state ====================
    private final Random clientRand = new Random();
    private int[] beamIndices;
    private boolean beamVisible = true;
    private final List<SubArc> subArcs = new ArrayList<>();
    private CubePointFactory cubePoints;
    private int surroundAge;
    private int initializedMode = -1;
    private int initializedStyle = -1;

    public ElectroArcEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    // ==================== Builder Methods ====================

    public ElectroArcEntity setBeamPattern(ArcPatterns.Pattern pattern) {
        this.entityData.set(DATA_MODE, MODE_BEAM);
        this.entityData.set(DATA_STYLE, pattern.ordinal());
        return this;
    }

    public ElectroArcEntity setBeam(double length) {
        this.entityData.set(DATA_MODE, MODE_BEAM);
        this.entityData.set(DATA_BEAM_LENGTH, (float) length);
        return this;
    }

    public ElectroArcEntity setLengthFixed(boolean fixed) {
        this.entityData.set(DATA_LENGTH_FIXED, fixed);
        return this;
    }

    public ElectroArcEntity setSurroundType(ArcPatterns.SurroundType type) {
        this.entityData.set(DATA_MODE, MODE_SURROUND);
        this.entityData.set(DATA_STYLE, type.ordinal());
        return this;
    }

    /** 旧 EntityIntensifyEffect：THIN 模板 + 定时从身体高度生成短命电弧。 */
    public ElectroArcEntity setIntensify() {
        this.entityData.set(DATA_MODE, MODE_SURROUND);
        this.entityData.set(DATA_STYLE, SURROUND_INTENSIFY);
        return this;
    }

    public ElectroArcEntity setSurround(double width, double height) {
        this.entityData.set(DATA_SURROUND_WIDTH, (float) width);
        this.entityData.set(DATA_SURROUND_HEIGHT, (float) height);
        return this;
    }

    public ElectroArcEntity setLife(int life) {
        this.entityData.set(DATA_LIFE, life);
        return this;
    }

    public ElectroArcEntity setWiggle(float texWiggle, float showWiggle, float hideWiggle) {
        this.entityData.set(DATA_TEX_WIGGLE, texWiggle);
        this.entityData.set(DATA_SHOW_WIGGLE, showWiggle);
        this.entityData.set(DATA_HIDE_WIGGLE, hideWiggle);
        return this;
    }

    /** 1.12.2 EntityArc 构造函数持有 player，用于 ViewOptimize 手部偏移修正。 */
    public ElectroArcEntity setOwner(Player player) {
        this.entityData.set(DATA_OWNER, Optional.of(player.getUUID()));
        return this;
    }

    @Override
    public Player getPlayer() {
        Optional<UUID> id = this.entityData.get(DATA_OWNER);
        if (id.isEmpty() || level() == null) return null;
        var box = new AABB(-3e7, -3e7, -3e7, 3e7, 3e7, 3e7);
        for (Player p : level().getEntitiesOfClass(Player.class, box)) {
            if (p.getUUID().equals(id.get())) return p;
        }
        return null;
    }

    public ElectroArcEntity followEntity(Entity entity) {
        this.entityData.set(DATA_TARGET_ID, entity.getId());
        return this;
    }

    /** 设置光束朝向（同时写入同步数据，旧版 setFromTo 的旋转结果）。 */
    public ElectroArcEntity setBeamRotation(float yaw, float pitch) {
        this.setYRot(yaw);
        this.setXRot(pitch);
        this.entityData.set(DATA_VIEW_YAW, yaw);
        this.entityData.set(DATA_VIEW_PITCH, pitch);
        return this;
    }

    /** Toggle rendering without removing the entity (old EntitySurroundArc.draw). */
    public ElectroArcEntity setDrawEnabled(boolean enabled) {
        this.entityData.set(DATA_DRAW_ENABLED, enabled);
        return this;
    }

    public boolean isDrawEnabled() {
        return this.entityData.get(DATA_DRAW_ENABLED);
    }

    // ==================== Entity Lifecycle ====================

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_MODE, MODE_BEAM);
        builder.define(DATA_STYLE, 0);
        builder.define(DATA_BEAM_LENGTH, 20.0f);
        builder.define(DATA_LENGTH_FIXED, true);
        builder.define(DATA_LIFE, 20);
        builder.define(DATA_TEX_WIGGLE, 0.5f);
        builder.define(DATA_SHOW_WIGGLE, 0.2f);
        builder.define(DATA_HIDE_WIGGLE, 0.2f);
        builder.define(DATA_DRAW_ENABLED, true);
        builder.define(DATA_SURROUND_WIDTH, 1.0f);
        builder.define(DATA_SURROUND_HEIGHT, 2.0f);
        builder.define(DATA_TARGET_ID, -1);
        builder.define(DATA_VIEW_YAW, 0.0f);
        builder.define(DATA_VIEW_PITCH, 0.0f);
        builder.define(DATA_OWNER, Optional.empty());
    }

    @Override
    public void tick() {
        super.tick();

        // Follow entity if targeting one
        int targetId = this.entityData.get(DATA_TARGET_ID);
        if (targetId >= 0) {
            Entity target = level().getEntity(targetId);
            if (target != null) {
                setPos(target.getX(), target.getY(), target.getZ());
                float yaw = target instanceof LivingEntity living ? living.yHeadRot : target.getYRot();
                this.setYRot(yaw);
                this.setXRot(target.getXRot());
                if (getMode() == MODE_SURROUND) {
                    this.entityData.set(DATA_VIEW_YAW, yaw);
                    this.entityData.set(DATA_VIEW_PITCH, target.getXRot());
                }
            }
        }

        if (level().isClientSide) {
            clientTick();
        }

        if (tickCount >= getLife()) {
            discard();
        }
    }

    private void clientTick() {
        ensureClientState();
        if (getMode() == MODE_BEAM) {
            ArcFactory.Arc[] patterns = ArcPatterns.get(getBeamPattern());
            if (beamIndices != null) {
                float texWiggle = getTexWiggle();
                for (int i = 0; i < beamIndices.length; i++) {
                    if (clientRand.nextDouble() < texWiggle) {
                        beamIndices[i] = clientRand.nextInt(patterns.length);
                    }
                }
            }
            if (beamVisible && clientRand.nextDouble() < getShowWiggle()) {
                beamVisible = false;
            } else if (!beamVisible && clientRand.nextDouble() < getHideWiggle()) {
                beamVisible = true;
            }
            return;
        }

        int style = getStyle();
        if (style == SURROUND_INTENSIFY) {
            spawnIntensifyGroup(surroundAge);
            surroundAge++;
        } else if (subArcs.isEmpty()) {
            generateSurroundArcs();
        }

        // old SubArcHandler.tick
        for (int i = 0; i < subArcs.size(); i++) {
            SubArc sa = subArcs.get(i);
            if (sa.isDead()) {
                subArcs.remove(i);
                i--;
            } else {
                sa.tick();
            }
        }
    }

    private void ensureClientState() {
        if (initializedMode == getMode() && initializedStyle == getStyle() && (getMode() == MODE_SURROUND || beamIndices != null)) {
            return;
        }
        initializedMode = getMode();
        initializedStyle = getStyle();
        beamIndices = null;
        beamVisible = true;
        subArcs.clear();
        surroundAge = 0;
        cubePoints = null;
        if (getMode() == MODE_BEAM) {
            ArcFactory.Arc[] patterns = ArcPatterns.get(getBeamPattern());
            beamIndices = new int[1];
            beamIndices[0] = clientRand.nextInt(patterns.length);
        } else {
            cubePoints = new CubePointFactory(getSurroundWidth(), getSurroundHeight(), getSurroundWidth(), true);
        }
    }

    private void generateSurroundArcs() {
        ArcPatterns.SurroundType type = getSurroundType();
        ArcFactory.Arc[] templates = ArcPatterns.templates(type);
        for (int i = 0; i < type.count; ++i) {
            addSubArc(cubePoints.next(), templates, 30);
        }
    }

    private void spawnIntensifyGroup(int age) {
        for (int i = 0; i < INTENSIFY_TICKS.length; i++) {
            if (INTENSIFY_TICKS[i] != age) continue;
            double ht = INTENSIFY_HEIGHTS[i];
            ArcFactory.Arc[] templates = ArcPatterns.templates(ArcPatterns.SurroundType.THIN);
            int gen = 3; // RandUtils.rangei(3, 4)
            while (gen-- > 0) {
                double phi = 0.5 + clientRand.nextDouble() * 0.1;
                double theta = clientRand.nextDouble() * Mth.TWO_PI;
                Vec3 pos = new Vec3(phi * Math.sin(theta), ht, phi * Math.cos(theta));
                addSubArc(pos, templates, 3);
            }
        }
    }

    private void addSubArc(Vec3 pos, ArcFactory.Arc[] templates, int life) {
        SubArc sa = new SubArc(pos, templates.length);
        sa.frameRate = 0.6;
        sa.switchRate = 0.7;
        sa.life = life;
        subArcs.add(sa);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double dist) {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    // ==================== Getters ====================

    public int getMode() {
        return this.entityData.get(DATA_MODE);
    }

    public int getStyle() {
        return this.entityData.get(DATA_STYLE);
    }

    public ArcPatterns.Pattern getBeamPattern() {
        int style = getStyle();
        ArcPatterns.Pattern[] values = ArcPatterns.Pattern.values();
        if (style < 0 || style >= values.length) return ArcPatterns.Pattern.WEAK;
        return values[style];
    }

    public ArcPatterns.SurroundType getSurroundType() {
        int style = getStyle();
        if (style < 0 || style >= SURROUND_INTENSIFY) return ArcPatterns.SurroundType.THIN;
        return ArcPatterns.SurroundType.values()[style];
    }

    public boolean isIntensify() {
        return getStyle() == SURROUND_INTENSIFY;
    }

    public boolean isLengthFixed() {
        return this.entityData.get(DATA_LENGTH_FIXED);
    }

    public double getBeamLength() {
        return this.entityData.get(DATA_BEAM_LENGTH);
    }

    public int getLife() {
        return this.entityData.get(DATA_LIFE);
    }

    public float getTexWiggle() {
        return this.entityData.get(DATA_TEX_WIGGLE);
    }

    public float getShowWiggle() {
        return this.entityData.get(DATA_SHOW_WIGGLE);
    }

    public float getHideWiggle() {
        return this.entityData.get(DATA_HIDE_WIGGLE);
    }

    public double getSurroundWidth() {
        return this.entityData.get(DATA_SURROUND_WIDTH);
    }

    public double getSurroundHeight() {
        return this.entityData.get(DATA_SURROUND_HEIGHT);
    }

    public float getBeamYaw() {
        return this.entityData.get(DATA_VIEW_YAW);
    }

    public float getBeamPitch() {
        return this.entityData.get(DATA_VIEW_PITCH);
    }

    // ==================== Renderer ====================

    @Override
    public boolean effectExpired(double now) {
        return isRemoved() || (level().isClientSide() && tickCount >= getLife());
    }

    /** Client-only effect drawer registration, initialized by EffectDrawerInit. */
    public static final class DrawerRegistration {
        static {
            EffectDrawers.register(ElectroArcEntity.class, (ent, ctx) ->
                    Renderer.draw((ElectroArcEntity) ent, ctx));
        }
        public static void init() {}
    }

    public static class Renderer extends EntityRenderer<ElectroArcEntity> {

        private static RenderType arcRenderType(String name, RenderStateShard.WriteMaskStateShard writeMask) {
            return RenderType.create(
                    name,
                    DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
                    VertexFormat.Mode.QUADS,
                    1024,
                    false,
                    true,
                    RenderType.CompositeState.builder()
                            .setShaderState(RenderStateShard.POSITION_COLOR_TEX_LIGHTMAP_SHADER)
                            .setTextureState(new RenderStateShard.TextureStateShard(ARC_TEXTURE, false, false))
                            .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                            .setCullState(RenderStateShard.NO_CULL)
                            .setLightmapState(RenderStateShard.LIGHTMAP)
                            .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                            .setWriteMaskState(writeMask)
                            .createCompositeState(false));
        }

        // 旧 EntityArc 未关闭深度写入；旧 EntitySurroundArc / SubArcHandler.drawAll 使用 glDepthMask(false)
        private static final RenderType beamRenderType =
                arcRenderType("academy_electro_arc_beam", RenderStateShard.COLOR_DEPTH_WRITE);
        private static final RenderType surroundRenderType =
                arcRenderType("academy_electro_arc_surround", RenderStateShard.COLOR_WRITE);

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        public static void draw(ElectroArcEntity entity, EffectDrawCtx ctx) {
            if (!entity.isDrawEnabled()) return;
            entity.ensureClientState();

            if (entity.getMode() == MODE_BEAM) {
                if (!entity.beamVisible) return;
                int[] idx = entity.beamIndices;
                if (idx == null || idx.length == 0) return;
                ArcFactory.Arc[] patterns = ArcPatterns.get(entity.getBeamPattern());

                ctx.pose().pushPose();
                // old EntityArc.Renderer: glRotatef(yaw + 90, 0, -1, 0); glRotatef(pitch, 0, 0, -1);
                ctx.pose().mulPose(Axis.YN.rotationDegrees(entity.getBeamYaw() + 90.0f));
                ctx.pose().mulPose(Axis.ZN.rotationDegrees(entity.getBeamPitch()));
                // 1.12.2 EntityArc.Renderer: if(viewOptimize) ViewOptimize.fix(arc)
                if (entity.getPlayer() != null) {
                    ViewOptimize.fix(ctx.pose(), entity);
                }

                VertexConsumer vc = ctx.buffers().getBuffer(beamRenderType);
                Matrix4f matrix = ctx.pose().last().pose();
                double limit = entity.isLengthFixed() ? 23333333.0 : entity.getBeamLength();
                for (int i : idx) {
                    patterns[i].draw(vc, matrix, limit);
                }
                ctx.pose().popPose();
            } else {
                ctx.pose().pushPose();
                // old EntitySurroundArc.Renderer: glRotatef(-rotationYaw, 0, 1, 0);
                ctx.pose().mulPose(Axis.YP.rotationDegrees(-entity.getBeamYaw()));

                VertexConsumer vc = ctx.buffers().getBuffer(surroundRenderType);
                ArcFactory.Arc[] templates = ArcPatterns.templates(
                        entity.isIntensify() ? ArcPatterns.SurroundType.THIN : entity.getSurroundType());
                for (SubArc sa : entity.subArcs) {
                    sa.draw(ctx.pose(), vc, templates);
                }
                ctx.pose().popPose();
            }
        }


        @Override
        public void render(ElectroArcEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        }
        @Override
        public ResourceLocation getTextureLocation(ElectroArcEntity entity) {
            return ARC_TEXTURE;
        }
    }
}
