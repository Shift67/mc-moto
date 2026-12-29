package yoyo.moto.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix3f;
import org.joml.Vector3f;
import yoyo.moto.MotoEntity;

public final class RiderPose {
    private RiderPose() { }
    /** 上半身往前趴幾度、手臂和腿相對垂直線往前幾度。 */
    private static final float TORSO = 42, ARM = 31, LEG = 4;
    private static final float RAD = (float) Math.PI / 180;

    /** 人跟著車一起傾斜和抬頭，再把上半身往前趴。此時座標是 +x 右、+y 上、-z 前。 */
    public static void lean(MotoEntity m, PoseStack ps, float dt) {
        MotoAnim a = MotoAnim.of(m);
        float up = 0.25f, fwd = 0.25f; // 車的原點在人的下方和前方
        ps.translate(0, -up, -fwd);
        ps.mulPose(Axis.XP.rotationDegrees(a.pitch(dt)));
        ps.mulPose(Axis.ZP.rotationDegrees(-a.lean(dt)));
        ps.translate(0, up, fwd);
        ps.translate(0, 0.7f, 0);
        ps.mulPose(Axis.XP.rotationDegrees(-TORSO));
        ps.translate(0, -0.7f, 0);
    }

    public static void apply(ModelPart head, ModelPart hat, ModelPart ra, ModelPart la, ModelPart rl, ModelPart ll) {
        // 先抵銷上半身前傾，再轉頭，這樣看旁邊時頭才不會歪一邊
        Vector3f r = new Matrix3f().rotateX(-TORSO * RAD).rotateY(head.yRot).rotateX(head.xRot).getEulerAnglesZYX(new Vector3f());
        head.xRot = r.x; head.yRot = r.y; head.zRot = r.z;
        hat.copyFrom(head);
        ra.xRot = la.xRot = -(TORSO + ARM) * RAD;
        ra.yRot = la.yRot = 0;
        ra.zRot = 0.10f; la.zRot = -0.10f;
        rl.xRot = ll.xRot = -(TORSO + LEG) * RAD;
        rl.yRot = 0.1f; ll.yRot = -0.1f;
        rl.zRot = 0.30f; ll.zRot = -0.30f;
        rl.yScale = ll.yScale = 0.78f; // 膝蓋彎著，看起來腿比較短
    }
}
