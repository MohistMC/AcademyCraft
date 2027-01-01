package cn.lambdalib2.util;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * 1.12.2 ViewOptimize：射线与手持特效在第一/第三人称下相对玩家手部原点的偏移修正。
 */
public final class ViewOptimize {

    public interface IAssociatePlayer {
        Player getPlayer();

        default HumanoidArm getArm() {
            return HumanoidArm.RIGHT;
        }
    }

    private static final double FIRST_X = -0.05, FIRST_Y = -0.25, FIRST_Z = 0.20;
    private static final double THIRD_X = 0.15, THIRD_Y = -0.80, THIRD_Z = 0.23;

    private ViewOptimize() {}

    public static boolean isFirstPerson(IAssociatePlayer entity) {
        Minecraft mc = Minecraft.getInstance();
        return mc.options.getCameraType().isFirstPerson() && mc.player == entity.getPlayer();
    }

    public static Vec3 getFixVector(IAssociatePlayer entity) {
        double mir = entity.getArm() == HumanoidArm.LEFT ? -1.0 : 1.0;
        return isFirstPerson(entity)
                ? new Vec3(FIRST_X, FIRST_Y, FIRST_Z * mir)
                : new Vec3(THIRD_X, THIRD_Y, THIRD_Z * mir);
    }

    public static void fix(PoseStack pose, IAssociatePlayer entity) {
        Vec3 v = getFixVector(entity);
        pose.translate(v.x, v.y, v.z);
    }

    /** 1.12.2 RendererRayBaseGlow：把手部修正向量按实体 yaw 旋转到世界坐标。 */
    public static Vec3 worldFixVector(IAssociatePlayer entity, float yawDeg) {
        Vec3 local = getFixVector(entity);
        double a = Math.toRadians(270.0 - yawDeg);
        double c = Math.cos(a), s = Math.sin(a);
        return new Vec3(c * local.x - s * local.z, local.y, s * local.x + c * local.z);
    }
}
