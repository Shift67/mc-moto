package yoyo.moto.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import yoyo.moto.Moto;
import yoyo.moto.MotoConfig;
import yoyo.moto.MotoEntity;

import java.io.Reader;

public class MotoClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(yoyo.moto.PavingBlock.ICE, net.minecraft.client.renderer.RenderType.translucent());
        MotoGpu.register();
        EntityRendererRegistry.register(Moto.MOTO, MotoRenderer::new);
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override public ResourceLocation getFabricId() { return Moto.id("mesh"); }
            @Override public void onResourceManagerReload(ResourceManager rm) {
                try (Reader in = rm.openAsReader(Moto.id("yoyo-moto-model.json")); Reader up = rm.openAsReader(Moto.id("yoyo-moto-upgrades.json"))) {
                    long t = System.nanoTime();
                    MotoMesh old = MotoRenderer.mesh;
                    MotoRenderer.mesh = MotoMesh.bake(in, up);
                    if (old != null) old.close();
                    Moto.LOG.info("機車模型合併完成：{} 面，{} 毫秒", MotoRenderer.mesh.quads, (System.nanoTime() - t) / 1000000);
                } catch (Exception e) { Moto.LOG.error("機車模型讀取失敗", e); }
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(Moto.PKT_CONFIG, (mc, h, buf, sender) -> {
            MotoConfig c = MotoConfig.read(buf);
            mc.execute(() -> MotoConfig.active = mc.hasSingleplayerServer() ? MotoConfig.local : c);
        });
        MotoEntity.clientTick = e -> MotoAnim.of(e).tick(e);
        Horn.register();
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { NitroClient.tick(); Horn.tick(mc); Headlight.tick(mc.level); });
        HudRenderCallback.EVENT.register(NitroClient::hud);
        ClientPlayNetworking.registerGlobalReceiver(Moto.PKT_FX, (mc, h, buf, sender) -> {
            int kind = buf.readByte();
            double x = buf.readDouble(), y = buf.readDouble(), z = buf.readDouble();
            mc.execute(() -> MotoSounds.effect(kind, x, y, z));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> MotoConfig.active = MotoConfig.local);
    }
}
