package yoyo.moto.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;
import yoyo.moto.Moto;
import yoyo.moto.MotoEntity;

public class MotoRenderer extends EntityRenderer<MotoEntity> {
    static final ResourceLocation TEXTURE = Moto.id("textures/entity/moto.png");
    static volatile MotoMesh mesh;
    /** 只給測試用：量「沒有車」的 FPS。 */
    static boolean hidden;

    public MotoRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0.7f; }
    @Override public ResourceLocation getTextureLocation(MotoEntity e) { return TEXTURE; }

    @Override public boolean shouldRender(MotoEntity e, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) {
        return !hidden && super.shouldRender(e, f, x, y, z);
    }

    @Override public void render(MotoEntity e, float yaw, float dt, PoseStack ps, MultiBufferSource buf, int light) {
        super.render(e, yaw, dt, ps, buf, light);
        MotoMesh m = mesh;
        if (m == null) return;
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-yaw - 90));
        MotoAnim a = MotoAnim.of(e);
        ps.mulPose(Axis.ZP.rotationDegrees(a.pitch(dt)));
        ps.mulPose(Axis.XP.rotationDegrees(a.lean(dt)));
        ps.scale(1 / 16f, 1 / 16f, 1 / 16f);
        RenderType type = RenderType.entitySolid(TEXTURE);
        int paint = Paint.main(e.color()), dark = Paint.dark(e.color());
        // 發光外框要走原版的緩衝區才畫得出來
        boolean gpu = MotoGpu.usable() && !(buf instanceof OutlineBufferSource);
        VertexConsumer vc = gpu ? null : buf.getBuffer(type);
        if (gpu) { m.upload(); MotoGpu.begin(type, light, paint, dark); }
        int pinR = e.hasLava() ? MotoMesh.PIN_LAVA : e.hasSea() ? MotoMesh.PIN_SEA : MotoMesh.PIN_STOCK, pinF = e.hasSea() ? MotoMesh.PIN_SEA : MotoMesh.PIN_STOCK;
        m.draw(MotoMesh.BODY, ps.last(), vc, light, paint, dark, MotoMesh.PIN_STOCK);
        if (e.hasSea()) m.draw(MotoMesh.SEA, ps.last(), vc, light, paint, dark, MotoMesh.PIN_STOCK);
        if (e.hasLava()) m.draw(MotoMesh.LAVA, ps.last(), vc, light, paint, dark, MotoMesh.PIN_STOCK);
        wheel(m, MotoMesh.REAR, MotoMesh.REAR_X, a.wheel(dt), ps, vc, light, paint, dark, pinR);
        // 前輪、前叉和把手繞著斜的轉向軸一起轉
        ps.translate(10.4f, 13.6f, 0);
        ps.mulPose(STEER_AXIS.rotationDegrees(-a.steer(dt)));
        ps.translate(-10.4f, -13.6f, 0);
        m.draw(MotoMesh.STEER, ps.last(), vc, light, paint, dark, MotoMesh.PIN_STOCK);
        wheel(m, MotoMesh.FRONT, MotoMesh.FRONT_X, a.wheel(dt), ps, vc, light, paint, dark, pinF);
        if (gpu) MotoGpu.end(type);
        ps.popPose();
        if (a.hasTrail()) a.drawTrail(e, dt, ps, buf.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE)), Paint.main(e.color()));
    }

    private static final Axis STEER_AXIS = Axis.of(new Vector3f(-2.1f, 4.95f, 0).normalize());

    private static void wheel(MotoMesh m, int part, float x, float angle, PoseStack ps, VertexConsumer vc, int light, int paint, int dark, int pin) {
        ps.pushPose();
        ps.translate(x, MotoMesh.AXLE_Y, 0);
        ps.mulPose(Axis.ZP.rotation(angle));
        ps.translate(-x, -MotoMesh.AXLE_Y, 0);
        m.draw(part, ps.last(), vc, light, paint, dark, pin);
        ps.popPose();
    }
}
