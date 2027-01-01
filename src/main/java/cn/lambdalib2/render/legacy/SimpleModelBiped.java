package cn.lambdalib2.render.legacy;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.PartPose;

/**
 * 1.12.2 SimpleModelBiped / ModelBiped(0.0f)：64x32 人形轮廓模型，
 * 供 tp_mark 序列贴图渲染传送落点的半透明人形预览。
 */
public final class SimpleModelBiped {

    private final ModelPart head;
    private final ModelPart hat;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public SimpleModelBiped() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4f, -8f, -4f, 8f, 8f, 8f),
                PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("hat",
                CubeListBuilder.create().texOffs(32, 0)
                        .addBox(-4f, -8f, -4f, 8f, 8f, 8f, new CubeDeformation(0.5f)),
                PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(16, 16).addBox(-4f, 0f, -2f, 8f, 12f, 4f),
                PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("rightArm",
                CubeListBuilder.create().texOffs(40, 16).addBox(-3f, -2f, -2f, 4f, 12f, 4f),
                PartPose.offset(-5f, 2f, 0f));
        mesh.getRoot().addOrReplaceChild("leftArm",
                CubeListBuilder.create().texOffs(32, 48).addBox(-1f, -2f, -2f, 4f, 12f, 4f),
                PartPose.offset(5f, 2f, 0f));
        mesh.getRoot().addOrReplaceChild("rightLeg",
                CubeListBuilder.create().texOffs(0, 16).addBox(-2f, 0f, -2f, 4f, 12f, 4f),
                PartPose.offset(-2f, 12f, 0f));
        mesh.getRoot().addOrReplaceChild("leftLeg",
                CubeListBuilder.create().texOffs(16, 48).addBox(-2f, 0f, -2f, 4f, 12f, 4f),
                PartPose.offset(2f, 12f, 0f));

        ModelPart baked = mesh.getRoot().bake(64, 32);
        head = baked.getChild("head");
        hat = baked.getChild("hat");
        body = baked.getChild("body");
        rightArm = baked.getChild("rightArm");
        leftArm = baked.getChild("leftArm");
        rightLeg = baked.getChild("rightLeg");
        leftLeg = baked.getChild("leftLeg");
    }

    public void draw(PoseStack pose, VertexConsumer delegate,
                     float r, float g, float b, float alpha, int light) {
        TintedVertexConsumer vc = new TintedVertexConsumer(delegate, r, g, b, alpha);
        int overlay = 0;
        head.render(pose, vc, light, overlay);
        body.render(pose, vc, light, overlay);
        rightArm.render(pose, vc, light, overlay);
        leftArm.render(pose, vc, light, overlay);
        rightLeg.render(pose, vc, light, overlay);
        leftLeg.render(pose, vc, light, overlay);
        hat.render(pose, vc, light, overlay);
    }

    /** 1.12.2 glColor4d 顶点色调制：ModelPart 默认输出白色，此处乘上旧版红/白色调与 alpha。 */
    private static final class TintedVertexConsumer implements VertexConsumer {
        private final VertexConsumer delegate;
        private final float r, g, b, a;

        private TintedVertexConsumer(VertexConsumer delegate, float r, float g, float b, float a) {
            this.delegate = delegate;
            this.r = r;
            this.g = g;
            this.b = b;
            this.a = a;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return delegate.addVertex(x, y, z);
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return delegate.setColor((int) (red * r), (int) (green * g), (int) (blue * b), (int) (alpha * a));
        }

        @Override
        public VertexConsumer setColor(int packed) {
            int red = packed & 0xFF;
            int green = packed >> 8 & 0xFF;
            int blue = packed >> 16 & 0xFF;
            int alpha = packed >> 24 & 0xFF;
            return delegate.setColor((int) (red * r), (int) (green * g),
                    (int) (blue * b), (int) (alpha * a));
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return delegate.setUv(u, v);
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return delegate.setUv1(u, v);
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return delegate.setUv2(u, v);
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return delegate.setNormal(x, y, z);
        }
    }
}
