package com.fals.threezone.mixin;

import com.fals.threezone.ZoneConfig;
import net.minecraft.client.world.ClientChunkManager;
import net.minecraft.util.math.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientChunkManager.class)
public class ClientChunkManagerZoneMixin {

    @Inject(method = "unload", at = @At("HEAD"), cancellable = true)
    private void onUnloadChunk(ChunkPos pos, CallbackInfo ci) {
        ZoneConfig cfg = ZoneConfig.INSTANCE;
        if (cfg.enabled && cfg.keepCachedChunks) {
            ci.cancel();
        }
    }
}
