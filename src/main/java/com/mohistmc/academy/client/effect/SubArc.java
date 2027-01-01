package com.mohistmc.academy.client.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Random;
import net.minecraft.world.phys.Vec3;

/**
 * 1.12.2 SubArc 移植：环绕电弧中的单个碎片电弧（位置、随机朝向、纹理/显隐抖动、寿命）。
 */
public final class SubArc {

    private static final Random RAND = new Random();

    final int templateCount;
    Vec3 pos;
    int texID;
    double rotX, rotY, rotZ;
    int tick;
    boolean draw;
    boolean dead;
    public double frameRate = 1.0;
    public double switchRate = 1.0;
    public int life = 30;

    public SubArc(Vec3 pos, int templateCount) {
        this.pos = pos;
        this.templateCount = templateCount;
        this.texID = RAND.nextInt(templateCount);
        this.rotX = RAND.nextDouble() * 360.0;
        this.rotY = RAND.nextDouble() * 360.0;
        this.rotZ = RAND.nextDouble() * 360.0;
    }

    public void tick() {
        if (RAND.nextDouble() < 0.5 * frameRate) {
            texID = RAND.nextInt(templateCount);
        }
        if (RAND.nextDouble() < 0.9) {
            tick++;
        }
        if (tick == life) {
            dead = true;
        }
        if (draw) {
            if (RAND.nextDouble() < 0.4 * switchRate) {
                draw = false;
            }
        } else {
            if (RAND.nextDouble() < 0.3 * switchRate) {
                draw = true;
            }
        }
    }

    public boolean isDead() {
        return dead;
    }

    public boolean isDraw() {
        return draw;
    }

    public void draw(PoseStack poseStack, VertexConsumer vc, ArcFactory.Arc[] templates) {
        if (dead || !draw) {
            return;
        }
        ArcFactory.Arc arc = templates[texID];
        poseStack.pushPose();
        poseStack.translate(pos.x, pos.y, pos.z);
        rotateAxis(poseStack, 0, rotZ);
        rotateAxis(poseStack, 1, rotY);
        rotateAxis(poseStack, 2, rotX);
        poseStack.scale(0.3f, 0.3f, 0.3f);
        poseStack.translate(-arc.length / 2.0, 0, 0);
        arc.draw(vc, poseStack.last().pose(), Double.MAX_VALUE);
        poseStack.popPose();
    }

    private static void rotateAxis(PoseStack poseStack, int axis, double degrees) {
        float deg = (float) degrees;
        poseStack.mulPose(switch (axis) {
            case 0 -> Axis.ZP.rotationDegrees(deg);
            case 1 -> Axis.YP.rotationDegrees(deg);
            default -> Axis.XP.rotationDegrees(deg);
        });
    }
}
