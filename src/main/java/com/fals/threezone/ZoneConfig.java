package com.fals.threezone;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;

public class ZoneConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = new File(FabricLoader.getInstance().getConfigDir().toFile(), "threezonechunks.json");

    public static ZoneConfig INSTANCE = new ZoneConfig();

    public boolean enabled = true;
    public int forwardConeDegrees = 160;   // 60 - 360° (default 160°)
    public int liveBubbleRadius = 1;       // 1 = 3x3 chunks around player, 0 = 1x1
    public boolean freezeForwardMeshing = true;
    public boolean keepCachedChunks = true;

    public static void load() {
        if (CONFIG_FILE.exists()) {
            try (FileReader reader = new FileReader(CONFIG_FILE)) {
                ZoneConfig loaded = GSON.fromJson(reader, ZoneConfig.class);
                if (loaded != null) {
                    INSTANCE = loaded;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        } else {
            save();
        }
    }

    public static void save() {
        try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
            GSON.toJson(INSTANCE, writer);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
