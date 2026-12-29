package yoyo.moto.client;

import net.fabricmc.fabric.api.client.sound.v1.FabricSoundInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import org.lwjgl.BufferUtils;
import yoyo.moto.Moto;
import yoyo.moto.MotoConfig;
import yoyo.moto.MotoEntity;

import javax.sound.sampled.AudioFormat;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Random;
import java.util.concurrent.CompletableFuture;

/** 所有聲音都用程式算出來，沒有用任何別人的音檔。 */
public class MotoSounds {
    private static final int RATE = 22050;
    private static final SoundEvent EVENT = SoundEvent.createVariableRangeEvent(Moto.id("synth"));
    static final short[] ENGINE = engine(), NITRO = nitro(), READY = ready(), HORN = horn(), STORE = sweep(620, 180, 0.32), SUMMON = sweep(180, 700, 0.38);

    // ------------------------------------------------------------ 合成

    /** 剛好一秒、頭尾接得起來的引擎聲；怠速和高速用播放速度調音高。 */
    private static short[] engine() {
        double[] a = new double[RATE];
        Random r = new Random(4);
        double[] amp = {0.5, 1, 0.55, 0.62, 0.3, 0.34, 0.2, 0.22, 0.12, 0.14, 0.08, 0.09};
        for (int h = 0; h < amp.length; h++) {
            double ph = r.nextDouble() * 6.28, f = 32 * (h + 1);
            for (int i = 0; i < RATE; i++) a[i] += amp[h] * Math.sin(2 * Math.PI * f * i / RATE + ph);
        }
        double low = 0;
        for (int pass = 0; pass < 2; pass++) { // 跑兩圈讓濾波器頭尾接得上
            Random n = new Random(9);
            for (int i = 0; i < RATE; i++) {
                low += (n.nextDouble() * 2 - 1 - low) * 0.18;
                double fire = Math.pow(Math.abs(Math.sin(Math.PI * 64 * i / RATE)), 6);
                if (pass == 1) a[i] = Math.tanh((a[i] * 0.5 + low * 2.2 * fire) * 0.9);
            }
        }
        return pcm(a, 0.55);
    }

    private static short[] nitro() {
        int n = (int) (RATE * 1.25);
        double[] a = new double[n];
        Random r = new Random(2);
        double low = 0, ph = 0;
        for (int i = 0; i < n; i++) {
            double t = (double) i / RATE, env = Math.min(1, t * 30) * Math.exp(-Math.max(0, t - 0.75) * 7);
            low += (r.nextDouble() * 2 - 1 - low) * (0.12 + 0.35 * Math.min(1, t * 2));
            ph += 2 * Math.PI * (90 + 160 * Math.min(1, t * 1.6)) / RATE;
            a[i] = env * (low * 1.3 + 0.35 * Math.tanh(2 * Math.sin(ph)));
        }
        return pcm(a, 0.7);
    }

    private static short[] ready() {
        int n = (int) (RATE * 0.28);
        double[] a = new double[n];
        for (int i = 0; i < n; i++) {
            double t = (double) i / RATE, u = t < 0.09 ? t : t - 0.09, f = t < 0.09 ? 880 : 1320;
            a[i] = Math.sin(2 * Math.PI * f * t) * Math.exp(-u * 18) * Math.min(1, u * 400);
        }
        return pcm(a, 0.4);
    }

    /** 兩個音疊在一起的短喇叭聲。 */
    private static short[] horn() {
        int n = (int) (RATE * 0.38);
        double[] a = new double[n];
        for (int i = 0; i < n; i++) {
            double t = (double) i / RATE, env = Math.min(1, t * 90) * Math.min(1, (0.38 - t) * 22);
            for (double f : new double[]{415, 523}) for (int h = 1; h <= 7; h++) a[i] += Math.sin(2 * Math.PI * f * h * t) / (h * 0.8 + 0.6);
            a[i] = env * Math.tanh(a[i] * 1.1);
        }
        return pcm(a, 0.6);
    }

    private static short[] sweep(double f0, double f1, double sec) {
        int n = (int) (RATE * sec);
        double[] a = new double[n];
        double ph = 0;
        for (int i = 0; i < n; i++) {
            double k = (double) i / n;
            ph += 2 * Math.PI * (f0 * Math.pow(f1 / f0, k)) / RATE;
            a[i] = (Math.sin(ph) + 0.3 * Math.sin(ph * 2)) * Math.sin(Math.PI * Math.min(1, k * 1.02)) ;
        }
        return pcm(a, 0.35);
    }

    private static short[] pcm(double[] a, double gain) {
        double max = 1e-9;
        for (double d : a) max = Math.max(max, Math.abs(d));
        short[] s = new short[a.length];
        for (int i = 0; i < s.length; i++) s[i] = (short) (a[i] / max * gain * 32767);
        return s;
    }

    private static class Pcm implements AudioStream {
        private final short[] data;
        private final boolean loop;
        private int at;
        Pcm(short[] d, boolean loop) { data = d; this.loop = loop; }
        @Override public AudioFormat getFormat() { return new AudioFormat(RATE, 16, 1, true, false); }
        @Override public ByteBuffer read(int size) {
            int n = loop ? size / 2 : Math.min(size / 2, data.length - at);
            ByteBuffer b = BufferUtils.createByteBuffer(n * 2).order(ByteOrder.LITTLE_ENDIAN);
            for (int i = 0; i < n; i++) { b.putShort(data[at++]); if (loop && at == data.length) at = 0; }
            return b.flip();
        }
        @Override public void close() { }
    }

    // ------------------------------------------------------------ 播放

    private abstract static class Synth extends AbstractTickableSoundInstance implements FabricSoundInstance {
        private final short[] data;
        Synth(short[] data, boolean loop) {
            super(EVENT, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
            this.data = data;
            looping = loop;
        }
        @Override public CompletableFuture<AudioStream> getAudioStream(SoundBufferLibrary lib, ResourceLocation id, boolean loop) {
            return CompletableFuture.completedFuture(new Pcm(data, looping));
        }
        @Override public boolean canStartSilent() { return true; }
    }

    private static class OneShot extends Synth {
        OneShot(short[] data, float vol, MotoEntity at, double x, double y, double z) {
            super(data, false);
            volume = vol * MotoConfig.local.volume();
            this.x = x; this.y = y; this.z = z;
            follow = at;
        }
        private final MotoEntity follow;
        @Override public void tick() { if (follow != null && !follow.isRemoved()) { x = follow.getX(); y = follow.getY(); z = follow.getZ(); } }
    }

    /** 引擎聲跟著車跑，音高跟著車速。 */
    static class Engine extends Synth {
        private final MotoEntity bike;
        Engine(MotoEntity b) {
            super(ENGINE, true);
            bike = b;
            volume = 0;
            pitch = 0.55f;
            tick();
        }
        @Override public void tick() {
            if (bike.isRemoved() || !bike.isVehicle()) {
                volume -= 0.08f;
                if (volume <= 0) stop();
                return;
            }
            x = bike.getX(); y = bike.getY(); z = bike.getZ();
            float v = (float) Math.min(1.6, MotoAnim.of(bike).speed / MotoConfig.active.maxSpeed());
            pitch = Mth.lerp(0.25f, pitch, 0.55f + 0.95f * v);
            volume = Mth.lerp(0.2f, volume, (0.28f + 0.3f * Math.min(1, v)) * MotoConfig.local.volume());
        }
        boolean finished() { return isStopped(); }
    }

    static void at(short[] data, float vol, double x, double y, double z) { Minecraft.getInstance().getSoundManager().play(new OneShot(data, vol, null, x, y, z)); }
    static void on(short[] data, float vol, MotoEntity e) { Minecraft.getInstance().getSoundManager().play(new OneShot(data, vol, e, e.getX(), e.getY(), e.getZ())); }

    /** 伺服器通知的一次性音效。 */
    static void effect(int kind, double x, double y, double z) {
        if (kind == Moto.FX_STORE) at(STORE, 0.7f, x, y, z);
        else if (kind == Moto.FX_SUMMON) at(SUMMON, 0.7f, x, y, z);
        else if (kind == Moto.FX_NITRO) at(NITRO, 0.9f, x, y, z);
        else if (kind == Moto.FX_HORN) at(HORN, 1f, x, y, z);
    }

    /** 測試用：確認聲音系統有接受。 */
    public static Sound resolved() {
        OneShot s = new OneShot(READY, 0.1f, null, 0, 0, 0);
        s.resolve(Minecraft.getInstance().getSoundManager());
        return s.getSound();
    }
}
