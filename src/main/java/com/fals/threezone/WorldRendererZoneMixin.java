package com.fals.threezone.mixin;

import com.fals.threezone.ThreeZoneClient;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public abstract class WorldRendererZoneMixin {

    @Invoker("scheduleChunkRender")
    public abstract void invokeScheduleChunkRender(int x, int y, int z, boolean important);

    @Inject(method = "scheduleChunkRender", at = @At("HEAD"), cancellable = true)
    private void onScheduleChunkRender(int x, int y, int z, boolean important, CallbackInfo ci) {
        if (!ThreeZoneClient.shouldAllowChunkMesh(x, z)) {
            ci.cancel();
        }
    }
}
