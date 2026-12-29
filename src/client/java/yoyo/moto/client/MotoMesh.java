package yoyo.moto.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/** 把 367 個方塊合併成四塊網格：車身、轉向組、前輪、後輪。看不到的面直接丟掉。 */
public class MotoMesh {
    static final int BODY = 0, STEER = 1, FRONT = 2, REAR = 3;
    // 順序要和 tools/make_textures.py 一樣
    private static final List<String> TILES = List.of("paint", "paint2", "tire", "tread", "rim", "pin", "disc", "metal", "gold", "dark",
        "engine", "radiator", "frame", "chain", "vent", "white", "lamp", "glass", "screen", "rubber", "seat", "tail", "amber", "exh");
    /** 前後輪軸心，單位是 1/16 格。 */
    static final float FRONT_X = 13.6f, REAR_X = -12.6f, AXLE_Y = 5.6f;

    private static final int STRIDE = 24;
    private final float[][] parts = new float[4][];
    public int quads;

    private static class Box {
        int part, tile;
        Vector3f pos, half;
        Matrix3f rot, inv;
        boolean contains(Vector3f p, Vector3f tmp) {
            p.sub(pos, tmp).mul(inv);
            return Math.abs(tmp.x) < half.x && Math.abs(tmp.y) < half.y && Math.abs(tmp.z) < half.z;
        }
    }

    private static int partOf(int i) {
        if (i <= 75 || i >= 152 && i <= 179) return FRONT;
        if (i <= 151 || i >= 182 && i <= 205) return REAR;
        if (i <= 181 || i <= 220 || i >= 319 && i <= 324) return STEER;
        return BODY;
    }

    private static Vector3f vec(JsonArray a, float k) { return new Vector3f(a.get(0).getAsFloat() * k, a.get(1).getAsFloat() * k, a.get(2).getAsFloat() * k); }

    static MotoMesh bake(Reader in) {
        JsonObject json = JsonParser.parseReader(in).getAsJsonObject();
        List<List<Box>> groups = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        int index = 0;
        for (JsonElement e : json.getAsJsonArray("boxes")) {
            JsonObject o = e.getAsJsonObject();
            Box b = new Box();
            b.part = partOf(index);
            b.tile = TILES.indexOf(o.get("mat").getAsString());
            b.pos = vec(o.getAsJsonArray("pos"), 1);
            b.half = vec(o.getAsJsonArray("size"), 0.5f);
            Vector3f r = vec(o.getAsJsonArray("rot"), (float) Math.PI / 180);
            b.rot = new Matrix3f().rotateZ(r.z).rotateY(r.y).rotateX(r.x);
            b.inv = b.rot.transpose(new Matrix3f());
            groups.get(b.part).add(b);
            index++;
        }
        MotoMesh mesh = new MotoMesh();
        for (int p = 0; p < 4; p++) {
            List<float[]> out = new ArrayList<>();
            List<Box> boxes = groups.get(p);
            for (Box b : boxes) for (int f = 0; f < 6; f++) addFace(out, boxes, b, f);
            float[] all = new float[out.size() * STRIDE];
            for (int i = 0; i < out.size(); i++) System.arraycopy(out.get(i), 0, all, i * STRIDE, STRIDE);
            mesh.parts[p] = all;
            mesh.quads += out.size();
        }
        return mesh;
    }

    private static void addFace(List<float[]> out, List<Box> boxes, Box b, int face) {
        int axis = face / 2, ua = (axis + 1) % 3, va = (axis + 2) % 3;
        float sign = face % 2 == 0 ? 1 : -1;
        Vector3f n = new Vector3f().setComponent(axis, sign), u = new Vector3f().setComponent(ua, b.half.get(ua) * sign), v = new Vector3f().setComponent(va, b.half.get(va));
        Vector3f c = new Vector3f().setComponent(axis, b.half.get(axis) * sign);
        for (Vector3f w : new Vector3f[]{n, u, v, c}) w.mul(b.rot);
        c.add(b.pos);

        // 整面都埋在同一組的其他方塊裡就不畫
        boolean hidden = true;
        Vector3f s = new Vector3f(), tmp = new Vector3f();
        search:
        for (int i = 0; i < 6 && hidden; i++) for (int j = 0; j < 6; j++) {
            float a = (i + 0.5f) / 3 - 1, d = (j + 0.5f) / 3 - 1;
            s.set(c).fma(a * 0.99f, u).fma(d * 0.99f, v).fma(0.01f, n);
            boolean in = false;
            for (Box o : boxes) if (o != b && o.contains(s, tmp)) { in = true; break; }
            if (!in) { hidden = false; break search; }
        }
        if (hidden) return;

        float[] q = new float[STRIDE];
        float w = Math.min(15.8f, b.half.get(ua) * 2), h = Math.min(15.8f, b.half.get(va) * 2);
        int hash = Math.abs((int) (b.pos.x * 31 + b.pos.y * 57 + b.pos.z * 91) + face * 13);
        float u0 = b.tile % 8 * 16 + hash % (int) (16.8f - w) + 0.1f, v0 = b.tile / 8 * 16 + hash / 7 % (int) (16.8f - h) + 0.1f;
        int[][] k = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int i = 0; i < 4; i++) {
            s.set(c).fma(k[i][0], u).fma(k[i][1], v);
            q[i * 5] = s.x; q[i * 5 + 1] = s.y; q[i * 5 + 2] = s.z;
            q[i * 5 + 3] = (u0 + (k[i][0] + 1) / 2f * w) / 128;
            q[i * 5 + 4] = (v0 + (k[i][1] + 1) / 2f * h) / 64;
        }
        q[20] = n.x; q[21] = n.y; q[22] = n.z; q[23] = b.tile;
        out.add(q);
    }

    void draw(int part, PoseStack.Pose pose, VertexConsumer vc, int light, int paint, int paint2) {
        float[] a = parts[part];
        Matrix4f m = pose.pose();
        Vector3f p = new Vector3f(), n = new Vector3f();
        // 一般畫面的鏡頭在原點，背對鏡頭的面不用送；光影的陰影是平行投影，不能這樣省
        boolean cull = RenderSystem.getProjectionMatrix().m33() == 0;
        for (int i = 0; i < a.length; i += STRIDE) {
            int tile = (int) a[i + 23];
            int rgb = tile == 0 ? paint : tile == 1 ? paint2 : 0xffffff;
            int lit = tile == 16 || tile == 18 || tile == 21 ? LightTexture.FULL_BRIGHT : light; // 大燈、儀表、尾燈
            float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, b = (rgb & 255) / 255f;
            n.set(a[i + 20], a[i + 21], a[i + 22]).mul(pose.normal());
            if (cull && m.transformPosition(a[i], a[i + 1], a[i + 2], p).dot(n) >= 0) continue;
            for (int j = i; j < i + 20; j += 5) {
                m.transformPosition(a[j], a[j + 1], a[j + 2], p);
                vc.vertex(p.x, p.y, p.z, r, g, b, 1, a[j + 3], a[j + 4], OverlayTexture.NO_OVERLAY, lit, n.x, n.y, n.z);
            }
        }
    }
}
