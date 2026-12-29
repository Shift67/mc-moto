package yoyo.moto.client;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import yoyo.moto.Moto;
import yoyo.moto.client.mixin.RenderSystemAccessor;

import java.lang.reflect.Method;

/** 模型只送一次到顯示卡，之後每格只給位置、顏色和亮度。開光影時不能用，改走 MotoMesh.draw。 */
final class MotoGpu {
    static boolean enabled = true;
    private static ShaderInstance shader;
    private static Object iris;
    private static Method irisInUse;

    static void register() {
        CoreShaderRegistrationCallback.EVENT.register(c -> c.register(Moto.id("moto"), DefaultVertexFormat.NEW_ENTITY, s -> shader = s));
        if (FabricLoader.getInstance().isModLoaded("iris")) try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            iris = api.getMethod("getInstance").invoke(null);
            irisInUse = api.getMethod("isShaderPackInUse");
        } catch (Throwable t) {
            enabled = false;
            Moto.LOG.warn("問不到 Iris 有沒有開光影，車子一律用相容的畫法", t);
        }
    }

    static boolean usable() {
        if (!enabled || shader == null) return false;
        if (irisInUse == null) return true;
        try { return !(boolean) irisInUse.invoke(iris); } catch (Throwable t) { return enabled = false; }
    }

    static VertexBuffer upload(float[] a) {
        BufferBuilder b = new BufferBuilder(Math.max(256, a.length / MotoMesh.STRIDE * 4 * DefaultVertexFormat.NEW_ENTITY.getVertexSize()));
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
        for (int i = 0; i < a.length; i += MotoMesh.STRIDE) {
            int tile = (int) a[i + 23], tag = tile < 2 ? tile + 1 : tile == MotoMesh.PIN_STOCK ? 3 : 0;
            for (int j = i; j < i + 20; j += 5)
                b.vertex(a[j], a[j + 1], a[j + 2]).color(tag, MotoMesh.glows(tile) ? 255 : 0, 0, 255).uv(a[j + 3], a[j + 4])
                    .overlayCoords(0).uv2(0).normal(a[i + 20], a[i + 21], a[i + 22]).endVertex();
        }
        VertexBuffer v = new VertexBuffer(VertexBuffer.Usage.STATIC);
        v.bind();
        v.upload(b.end());
        VertexBuffer.unbind();
        return v;
    }

    private static void set(String name, float x, float y, float z) {
        Uniform u = shader.getUniform(name);
        if (u != null) { u.set(x, y, z); u.upload(); }
    }

    /** 整台車共用的設定只送一次，之後每個零件只換位置。 */
    static void begin(RenderType type, int light, int paint, int paint2) {
        type.setupRenderState();
        shader.setSampler("Sampler0", RenderSystem.getShaderTexture(0));
        shader.setSampler("Sampler2", RenderSystem.getShaderTexture(2));
        shader.PROJECTION_MATRIX.set(RenderSystem.getProjectionMatrix());
        shader.INVERSE_VIEW_ROTATION_MATRIX.set(RenderSystem.getInverseViewRotationMatrix());
        shader.COLOR_MODULATOR.set(RenderSystem.getShaderColor());
        shader.FOG_START.set(RenderSystem.getShaderFogStart());
        shader.FOG_END.set(RenderSystem.getShaderFogEnd());
        shader.FOG_COLOR.set(RenderSystem.getShaderFogColor());
        shader.FOG_SHAPE.set(RenderSystem.getShaderFogShape().getIndex());
        shader.safeGetUniform("MotoLightmap").set((float) LightTexture.block(light), (float) LightTexture.sky(light));
        shader.apply();
        set("MotoPaint", (paint >> 16 & 255) / 255f, (paint >> 8 & 255) / 255f, (paint & 255) / 255f);
        set("MotoPaint2", (paint2 >> 16 & 255) / 255f, (paint2 >> 8 & 255) / 255f, (paint2 & 255) / 255f);
    }

    static void draw(VertexBuffer v, PoseStack.Pose pose, int pin) {
        // 原版的光線方向是鏡頭座標，換回模型座標，法向量就不用每格重算
        Matrix3f back = pose.normal().transpose(new Matrix3f());
        Vector3f[] l = RenderSystemAccessor.lights();
        Vector3f a = l[0].mul(back, new Vector3f()), b = l[1].mul(back, new Vector3f());
        set("MotoLight0", a.x, a.y, a.z);
        set("MotoLight1", b.x, b.y, b.z);
        set("MotoPin", MotoMesh.pinU(pin), MotoMesh.pinV(pin), pin == MotoMesh.PIN_STOCK ? 0 : 1);
        shader.MODEL_VIEW_MATRIX.set(new Matrix4f(RenderSystem.getModelViewMatrix()).mul(pose.pose()));
        shader.MODEL_VIEW_MATRIX.upload();
        v.bind();
        v.draw();
    }

    static void end(RenderType type) {
        VertexBuffer.unbind();
        shader.clear();
        type.clearRenderState();
    }
    private MotoGpu() { }
}
