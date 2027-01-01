package com.mohistmc.academy.client.render;

import cn.lambdalib2.particle.Particle;
import com.mohistmc.academy.client.effect.ElectroArcEntity;
import com.mohistmc.academy.client.effect.MdBallEntity;
import com.mohistmc.academy.client.effect.MdRayBarrageEntity;
import com.mohistmc.academy.client.effect.MdRayEntity;
import com.mohistmc.academy.client.effect.MdShieldEntity;
import com.mohistmc.academy.client.effect.MeltdownBeamEntity;
import com.mohistmc.academy.client.effect.ParabolaEffectEntity;
import com.mohistmc.academy.client.effect.PlasmaBodyEffectEntity;
import com.mohistmc.academy.client.effect.RippleMarkEntity;
import com.mohistmc.academy.client.effect.ShieldEffectEntity;
import com.mohistmc.academy.client.effect.SpriteEffectEntity;
import com.mohistmc.academy.client.effect.TornadoVisualEntity;
import com.mohistmc.academy.client.effect.WaveEffectEntity;
import com.mohistmc.academy.entity.RailgunBeamEntity;
import com.mohistmc.academy.world.entity.BloodSplashEffectEntity;
import com.mohistmc.academy.world.entity.BloodSprayEffectEntity;
import com.mohistmc.academy.world.entity.MarkerEffectEntity;
import com.mohistmc.academy.world.entity.SmokeEffectEntity;
import com.mohistmc.academy.world.entity.TPMarkEntity;

/**
 * 仅在客户端 Dist 调用的特效绘制器注册入口（对应 1.12.2 @RegEntityRender 客户端注册）。
 * 各实体的 DrawerRegistration 嵌套类不从实体 <clinit> 引用，从而避免专用服务端
 * 在解析实体构造器方法句柄时加载 MultiBufferSource 等客户端类。
 */
public final class EffectDrawerInit {

    private EffectDrawerInit() {
    }

    public static void registerAll() {
        RailgunBeamEntity.DrawerRegistration.init();
        WaveEffectEntity.DrawerRegistration.init();
        ParabolaEffectEntity.DrawerRegistration.init();
        TornadoVisualEntity.DrawerRegistration.init();
        PlasmaBodyEffectEntity.DrawerRegistration.init();
        ElectroArcEntity.DrawerRegistration.init();
        RippleMarkEntity.DrawerRegistration.init();
        SpriteEffectEntity.DrawerRegistration.init();
        ShieldEffectEntity.DrawerRegistration.init();
        TPMarkEntity.DrawerRegistration.init();
        MarkerEffectEntity.DrawerRegistration.init();
        BloodSplashEffectEntity.DrawerRegistration.init();
        BloodSprayEffectEntity.DrawerRegistration.init();
        SmokeEffectEntity.DrawerRegistration.init();
        MdBallEntity.DrawerRegistration.init();
        MdRayEntity.DrawerRegistration.init();
        MdRayBarrageEntity.DrawerRegistration.init();
        MdShieldEntity.DrawerRegistration.init();
        MeltdownBeamEntity.DrawerRegistration.init();
        Particle.DrawerRegistration.init();
    }
}
