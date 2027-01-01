package cn.lambdalib2.particle;

import cn.lambdalib2.util.Color;
import net.minecraft.resources.ResourceLocation;

/** 1.12.2 ParticleFactory 使用的模板参数（不依赖世界实例）。 */
public class ParticleTemplate {

    public float size = 0.5f;
    public final Color color = new Color();
    public ResourceLocation texture;
    public int fadeInTime = 0;
    public boolean hasLight = false;
    public boolean needRigidbody = false;
    public boolean ignoreFrustumCheck = false;
    public double linearDrag = 0.98;
    public double gravity = 0.0;
    public int fadeAfterStart = -1;
    public int fadeAfterTime = 20;

    public void fadeAfter(int startTick, int fadeTick) {
        this.fadeAfterStart = startTick;
        this.fadeAfterTime = Math.max(1, fadeTick);
    }
}
