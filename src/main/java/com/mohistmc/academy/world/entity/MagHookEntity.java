package com.mohistmc.academy.world.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;

/** Magnetic hook carrying a flying block (old EntityMagHook / MagManipEntityBlock). */
public class MagHookEntity extends Entity {

    private BlockState carriedState = Blocks.IRON_BLOCK.defaultBlockState();
    private UUID owner;
    private float damage = 8.0f;
    private int life = 60;

    public MagHookEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public void configure(UUID owner, BlockState state, float damage) {
        this.owner = owner;
        this.carriedState = state;
        this.damage = damage;
    }

    public BlockState getCarriedState() {
        return carriedState;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;

        setPos(getX() + getDeltaMovement().x, getY() + getDeltaMovement().y, getZ() + getDeltaMovement().z);

        AABB box = new AABB(getX() - 0.6, getY() - 0.6, getZ() - 0.6,
                getX() + 0.6, getY() + 0.6, getZ() + 0.6);
        for (LivingEntity living : level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (owner != null && owner.equals(living.getUUID())) continue;
            Player attacker = owner == null ? null : level().getPlayerByUUID(owner);
            living.hurt(attacker != null ? living.damageSources().playerAttack(attacker)
                    : living.damageSources().magic(), damage);
            discard();
            return;
        }

        BlockPos pos = BlockPos.containing(getX(), getY(), getZ());
        if (!level().isEmptyBlock(pos)) {
            landOrDrop(pos);
            return;
        }

        if (--life <= 0) {
            landOrDrop(pos);
        }
    }

    private void landOrDrop(BlockPos pos) {
        if (level().isEmptyBlock(pos) && level().getBlockState(pos).isAir()
                && !level().isOutsideBuildHeight(pos)) {
            level().setBlock(pos, carriedState, 3);
        } else {
            level().destroyBlock(pos, false);
        }
        discard();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("owner")) owner = tag.getUUID("owner");
        damage = tag.getFloat("damage");
        life = tag.getInt("life");
        if (tag.contains("block")) {
            carriedState = NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK),
                    tag.getCompound("block"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (owner != null) tag.putUUID("owner", owner);
        tag.putFloat("damage", damage);
        tag.putInt("life", life);
        tag.put("block", NbtUtils.writeBlockState(carriedState));
    }

    public static class Renderer extends EntityRenderer<MagHookEntity> {

        public Renderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(MagHookEntity entity, float yaw, float partialTick,
                           PoseStack poseStack, @NotNull MultiBufferSource buffer, int packedLight) {
            poseStack.pushPose();
            poseStack.translate(-0.5, -0.5, -0.5);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                    entity.getCarriedState(), poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }

        @Override
        public ResourceLocation getTextureLocation(MagHookEntity entity) {
            return ResourceLocation.withDefaultNamespace("textures/atlas/blocks.png");
        }
    }
}
