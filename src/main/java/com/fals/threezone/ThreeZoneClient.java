package com.fals.threezone;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.math.ChunkPos;
import org.lwjgl.glfw.GLFW;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ThreeZoneClient implements ClientModInitializer {

    private static KeyBinding toggleKey;
    private static KeyBinding configKey;

    // Tracks chunks that have already been meshed once so forward horizon stays visible without constant rebuilds
    private static final Set<Long> builtOnceChunks = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private static int lastPlayerChunkX = Integer.MIN_VALUE;
    private static int lastPlayerChunkZ = Integer.MIN_VALUE;
    private static float lastSweepYaw = Float.NaN;

    @Override
    public void onInitializeClient() {
        ZoneConfig.load();

        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.threezone.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_J,
                KeyBinding.Category.MISC
        ));

        configKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.threezone.config",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_CONTROL,
                KeyBinding.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ZoneConfig cfg = ZoneConfig.INSTANCE;

            while (toggleKey.wasPressed()) {
                cfg.enabled = !cfg.enabled;
                ZoneConfig.save();
                builtOnceChunks.clear();
                lastPlayerChunkX = Integer.MIN_VALUE;
                lastPlayerChunkZ = Integer.MIN_VALUE;
                if (client.worldRenderer != null) {
                    client.worldRenderer.reload();
                }
                if (client.player != null) {
                    client.player.sendMessage(
                            Text.literal("§7[3ZoneChunks] " + (cfg.enabled ? "§aON (160° Cone)" : "§cOFF")),
                            true
                    );
                }
            }

            while (configKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new ZoneConfigScreen(null));
                }
            }

            if (!cfg.enabled || client.player == null || client.world == null || client.worldRenderer == null) {
                return;
            }

            ChunkPos current = client.player.getChunkPos();
            float yaw = client.player.getYaw();

            // When player enters a new chunk, refresh the new 3x3 live bubble so blocks are up to date
            if (current.x != lastPlayerChunkX || current.z != lastPlayerChunkZ) {
                lastPlayerChunkX = current.x;
                lastPlayerChunkZ = current.z;
                refreshLiveBubble(client, current.x, current.z, cfg.liveBubbleRadius);
            }

            // When camera turns significantly (> 25°), wake up newly visible forward chunks that haven't built yet
            if (Float.isNaN(lastSweepYaw) || Math.abs(wrapAngle(yaw - lastSweepYaw)) > 25.0f) {
                lastSweepYaw = yaw;
                wakeForwardHorizon(client, current.x, current.z, yaw, cfg);
            }
        });
    }

    private static void refreshLiveBubble(MinecraftClient client, int centerX, int centerZ, int radius) {
        int minSec = client.world.getBottomSectionCoord();
        int maxSec = client.world.getTopSectionCoord();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int cx = centerX + dx;
                int cz = centerZ + dz;
                for (int sy = minSec; sy <= maxSec; sy++) {
                    client.worldRenderer.scheduleBlockRender(cx, sy, cz);
                }
            }
        }
    }

    private static void wakeForwardHorizon(MinecraftClient client, int centerX, int centerZ, float yaw, ZoneConfig cfg) {
        int rd = client.options.getClampedViewDistance();
        int minSec = client.world.getBottomSectionCoord();
        int maxSec = client.world.getTopSectionCoord();
        double halfCone = cfg.forwardConeDegrees / 2.0;

        double rad = Math.toRadians(yaw);
        double lookX = -Math.sin(rad);
        double lookZ = Math.cos(rad);

        for (int dx = -rd; dx <= rd; dx++) {
            for (int dz = -rd; dz <= rd; dz++) {
                if (Math.abs(dx) <= cfg.liveBubbleRadius && Math.abs(dz) <= cfg.liveBubbleRadius) continue;
                int cx = centerX + dx;
                int cz = centerZ + dz;
                long key = ChunkPos.toLong(cx, cz);
                if (builtOnceChunks.contains(key)) continue;

                double len = Math.hypot(dx, dz);
                if (len == 0) continue;
                double dot = (dx / len) * lookX + (dz / len) * lookZ;
                double angle = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, dot))));

                if (angle <= halfCone) {
                    for (int sy = minSec; sy <= maxSec; sy++) {
                        client.worldRenderer.scheduleBlockRender(cx, sy, cz);
                    }
                }
            }
        }
    }

    public static boolean shouldAllowChunkMesh(int chunkX, int chunkZ) {
        ZoneConfig cfg = ZoneConfig.INSTANCE;
        if (!cfg.enabled) return true;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null) return true;

        ChunkPos playerPos = client.player.getChunkPos();
        int dx = chunkX - playerPos.x;
        int dz = chunkZ - playerPos.z;

        // ZONE 1: 3x3 Live Combat Bubble -> Always allow real-time meshing
        if (Math.abs(dx) <= cfg.liveBubbleRadius && Math.abs(dz) <= cfg.liveBubbleRadius) {
            return true;
        }

        // Calculate angle from player's horizontal look direction to this chunk
        double rad = Math.toRadians(client.player.getYaw());
        double lookX = -Math.sin(rad);
        double lookZ = Math.cos(rad);
        double len = Math.hypot(dx, dz);
        double dot = (dx / len) * lookX + (dz / len) * lookZ;
        double angle = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, dot))));

        // ZONE 3: Rear Dead-Zone (outside 160° forward cone) -> Block all meshing
        if (angle > (cfg.forwardConeDegrees / 2.0)) {
            return false;
        }

        // ZONE 2: Forward 160° Horizon -> Allow 1 initial mesh so it becomes visible, then freeze re-meshing
        if (cfg.freezeForwardMeshing) {
            long key = ChunkPos.toLong(chunkX, chunkZ);
            return builtOnceChunks.add(key);
        }

        return true;
    }

    private static float wrapAngle(float deg) {
        deg %= 360.0f;
        if (deg >= 180.0f) deg -= 360.0f;
        if (deg < -180.0f) deg += 360.0f;
        return deg;
    }
}
