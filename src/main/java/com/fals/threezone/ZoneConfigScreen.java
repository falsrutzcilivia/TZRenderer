package com.fals.threezone;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

public class ZoneConfigScreen extends Screen {
    private final Screen parent;

    public ZoneConfigScreen(Screen parent) {
        super(Text.literal("ThreeZoneChunks Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        ZoneConfig cfg = ZoneConfig.INSTANCE;
        int centerX = this.width / 2 - 100;
        int y = 24;
        int step = 24;

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("3-Zone Optimizer: " + (cfg.enabled ? "ON" : "OFF")),
                btn -> {
                    cfg.enabled = !cfg.enabled;
                    btn.setMessage(Text.literal("3-Zone Optimizer: " + (cfg.enabled ? "ON" : "OFF")));
                    if (this.client != null && this.client.worldRenderer != null) {
                        this.client.worldRenderer.reload();
                    }
                }).dimensions(centerX, y, 200, 20).build());
        y += step;

        this.addDrawableChild(new SliderWidget(centerX, y, 200, 20,
                Text.literal("Forward Cone: " + cfg.forwardConeDegrees + "°"),
                (cfg.forwardConeDegrees - 60) / 300.0) {
            @Override
            protected void updateMessage() {
                setMessage(Text.literal("Forward Cone: " + cfg.forwardConeDegrees + "°"));
            }

            @Override
            protected void applyValue() {
                cfg.forwardConeDegrees = 60 + (int) Math.round(this.value * 300.0);
            }
        });
        y += step;

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Live Bubble: " + (cfg.liveBubbleRadius == 0 ? "1x1 (Standing)" : "3x3 (Combat)")),
                btn -> {
                    cfg.liveBubbleRadius = (cfg.liveBubbleRadius == 0) ? 1 : 0;
                    btn.setMessage(Text.literal("Live Bubble: " + (cfg.liveBubbleRadius == 0 ? "1x1 (Standing)" : "3x3 (Combat)")));
                }).dimensions(centerX, y, 200, 20).build());
        y += step;

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Freeze Forward Re-Mesh: " + (cfg.freezeForwardMeshing ? "True" : "False")),
                btn -> {
                    cfg.freezeForwardMeshing = !cfg.freezeForwardMeshing;
                    btn.setMessage(Text.literal("Freeze Forward Re-Mesh: " + (cfg.freezeForwardMeshing ? "True" : "False")));
                }).dimensions(centerX, y, 200, 20).build());
        y += step;

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Keep Cached Horizon: " + (cfg.keepCachedChunks ? "True" : "False")),
                btn -> {
                    cfg.keepCachedChunks = !cfg.keepCachedChunks;
                    btn.setMessage(Text.literal("Keep Cached Horizon: " + (cfg.keepCachedChunks ? "True" : "False")));
                }).dimensions(centerX, y, 200, 20).build());
        y += step + 6;

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Save & Close"),
                btn -> {
                    ZoneConfig.save();
                    if (this.client != null) {
                        this.client.setScreen(this.parent);
                    }
                }).dimensions(centerX, y, 200, 20).build());
    }

    @Override
    public void close() {
        ZoneConfig.save();
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }
}
