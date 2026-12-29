package yoyo.moto.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import yoyo.moto.Moto;
import yoyo.moto.MotoEntity;

public class MotoRenderer extends EntityRenderer<MotoEntity> {
    static final ResourceLocation TEXTURE = Moto.id("textures/entity/moto.png");
    static volatile MotoMesh mesh;

    public MotoRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0.7f; }
    @Override public ResourceLocation getTextureLocation(MotoEntity e) { return TEXTURE; }

    @Override public void render(MotoEntity e, float yaw, float dt, PoseStack ps, MultiBufferSource buf, int light) {
        super.render(e, yaw, dt, ps, buf, light);
        MotoMesh m = mesh;
        if (m == null) return;
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-yaw - 90));
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        VertexConsumer vc = buf.getBuffer(RenderType.entitySolid(TEXTURE));
        for (int part = 0; part < 4; part++) m.draw(part, ps.last(), vc, light, 0xc8141c, 0x7d0c12);
        ps.popPose();
        MotoAnim.of(e).drawTrail(e, dt, ps, buf.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE)), 0xc8141c);
    }
}
