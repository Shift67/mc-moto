package yoyo.moto.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import yoyo.moto.MotoEntity;

import java.util.ArrayDeque;

/** 只有畫面需要的狀態，每台車一份。 */
public class MotoAnim {
    private static final int TRAIL = 14;
    private final ArrayDeque<Vec3[]> trail = new ArrayDeque<>();

    static MotoAnim of(MotoEntity e) {
        if (!(e.clientData instanceof MotoAnim)) e.clientData = new MotoAnim();
        return (MotoAnim) e.clientData;
    }

    /** 模型座標（1/16 格）換成世界座標。 */
    static Vec3 world(MotoEntity e, double fwd, double up, double right) {
        double r = Math.toRadians(e.getYRot()), s = Math.sin(r), c = Math.cos(r);
        return new Vec3(e.getX() + (-s * fwd - c * right) / 16, e.getY() + up / 16, e.getZ() + (c * fwd - s * right) / 16);
    }

    void tick(MotoEntity e) {
        boolean boost = e.isBoosting();
        if (boost) {
            Vec3 p = world(e, -12.5, 9.2, 3.75), back = world(e, -20, 9.6, 3.75).subtract(p);
            Vec3 v = e.position().subtract(e.xo, e.yo, e.zo);
            for (int i = 0; i < 5; i++) {
                double k = e.level().random.nextDouble();
                Vec3 at = p.subtract(v.scale(k));
                e.level().addParticle(i == 4 ? ParticleTypes.SMOKE : ParticleTypes.FLAME, true, at.x, at.y, at.z,
                    v.x * 0.55 + back.x * 0.12, v.y * 0.5 + back.y * 0.1, v.z * 0.55 + back.z * 0.12);
            }
        }
        if (boost) trail.addFirst(new Vec3[]{world(e, -16.2, 16, -1), world(e, -16.2, 16, 1)});
        else if (!trail.isEmpty()) trail.addFirst(new Vec3[0]); // 噴完後空的節點把舊光軌往後推
        while (trail.size() > TRAIL) trail.removeLast();
        if (trail.stream().allMatch(a -> a.length == 0)) trail.clear();
        e.wideCulling = !trail.isEmpty();
    }

    /** 尾燈光軌：方塊風的實心色帶，越舊越細越淡。 */
    void drawTrail(MotoEntity e, float dt, PoseStack ps, VertexConsumer vc, int rgb) {
        double ox = Mth.lerp(dt, e.xo, e.getX()), oy = Mth.lerp(dt, e.yo, e.getY()), oz = Mth.lerp(dt, e.zo, e.getZ());
        Matrix4f m = ps.last().pose();
        for (int side = 0; side < 2; side++) {
            Vec3 a = null;
            int i = 0;
            for (Vec3[] node : trail) {
                Vec3 b = node.length == 0 ? null : node[side].subtract(ox, oy, oz);
                if (a != null && b != null) {
                    float alpha = 1 - (float) i / TRAIL, h = 0.05f * (0.4f + 0.6f * alpha);
                    quad(m, ps, vc, a, b, 0, h, 0, rgb, alpha);
                    Vec3 d = b.subtract(a);
                    double len = Math.max(1e-4, Math.hypot(d.x, d.z));
                    quad(m, ps, vc, a, b, (float) (-d.z / len) * h, 0, (float) (d.x / len) * h, rgb, alpha);
                }
                a = b;
                i++;
            }
        }
    }

    private static void quad(Matrix4f m, PoseStack ps, VertexConsumer vc, Vec3 a, Vec3 b, float ux, float uy, float uz, int rgb, float alpha) {
        float[][] p = {{(float) a.x - ux, (float) a.y - uy, (float) a.z - uz}, {(float) a.x + ux, (float) a.y + uy, (float) a.z + uz},
            {(float) b.x + ux, (float) b.y + uy, (float) b.z + uz}, {(float) b.x - ux, (float) b.y - uy, (float) b.z - uz}};
        for (float[] q : p)
            vc.vertex(m, q[0], q[1], q[2]).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, (int) (alpha * 230)).uv(120 / 128f, 56 / 64f)
              .overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).uv2(net.minecraft.client.renderer.LightTexture.FULL_BRIGHT)
              .normal(ps.last().normal(), 0, 1, 0).endVertex();
    }
}
