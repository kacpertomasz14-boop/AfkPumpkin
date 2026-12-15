
package pl.afkpumpkin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class AfkPumpkinScreen extends Screen {

    private final Screen parent;

    private String tab = "GŁÓWNA";

    private static final int PURPLE = 0xFFB66CFF;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GREY = 0xFFB5A9C9;
    private static final int DARK = 0xFF100A1D;

    public AfkPumpkinScreen() {
        this(null);
    }

    public AfkPumpkinScreen(Screen parent) {
        super(Component.literal("AfkPumpkin"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearWidgets();

        int center = width / 2;
        int left = center - 145;
        int top = 65;

        addRenderableWidget(Button.builder(
                Component.literal("GŁÓWNA"),
                b -> changeTab("GŁÓWNA"))
                .bounds(left, 35, 85, 22).build());

        addRenderableWidget(Button.builder(
                Component.literal("FUNKCJE"),
                b -> changeTab("FUNKCJE"))
                .bounds(left + 90, 35, 85, 22).build());

        addRenderableWidget(Button.builder(
                Component.literal("ZASIĘGI"),
                b -> changeTab("ZASIĘGI"))
                .bounds(left + 180, 35, 85, 22).build());

        addRenderableWidget(Button.builder(
                Component.literal("STATYSTYKI"),
                b -> changeTab("STATYSTYKI"))
                .bounds(left + 270, 35, 95, 22).build());

        switch (tab) {
            case "GŁÓWNA" -> createMain(left, top);
            case "FUNKCJE" -> createFeatures(left, top);
            case "ZASIĘGI" -> createRanges(left, top);
            case "STATYSTYKI" -> createStats(left, top);
        }

        addRenderableWidget(Button.builder(
                Component.literal("ZAPISZ USTAWIENIA"),
                b -> {
                    AfkConfig.get().save();
                    b.setMessage(Component.literal("ZAPISANO!"));
                })
                .bounds(center - 145, height - 38, 140, 22)
                .build());

        addRenderableWidget(Button.builder(
                Component.literal("ZAMKNIJ"),
                b -> onClose())
                .bounds(center + 5, height - 38, 140, 22)
                .build());
    }

    private void changeTab(String newTab) {
        tab = newTab;
        init();
    }

    private void createMain(int left, int top) {
        AfkConfig cfg = AfkConfig.get();

        addRenderableWidget(Button.builder(
                Component.literal(
                        "MOD: " + (cfg.isEnabled(Feature.ENABLED)
                                ? "WŁĄCZONY"
                                : "WYŁĄCZONY")),
                b -> {
                    cfg.toggle(Feature.ENABLED);
                    cfg.save();
                    init();
                })
                .bounds(left + 55, top + 5, 250, 30)
                .build());

        addRenderableWidget(Button.builder(
                Component.literal("OTWÓRZ USTAWIENIA FUNKCJI"),
                b -> changeTab("FUNKCJE"))
                .bounds(left + 55, top + 50, 250, 25)
                .build());

        addRenderableWidget(Button.builder(
                Component.literal("KONFIGURUJ ZASIĘGI"),
                b -> changeTab("ZASIĘGI"))
                .bounds(left + 55, top + 85, 250, 25)
                .build());

        addRenderableWidget(Button.builder(
                Component.literal("PRZYWRÓĆ DOMYŚLNE"),
                b -> {
                    cfg.resetDefaults();
                    init();
                })
                .bounds(left + 55, top + 120, 250, 25)
                .build());
    }

    private void createFeatures(int left, int top) {
        AfkConfig cfg = AfkConfig.get();

        Feature[] features = {
                Feature.AUTO_MINE,
                Feature.AUTO_PLACE,
                Feature.AUTO_TOOL,
                Feature.AUTO_COLLECT,
                Feature.AUTO_DETECT,
                Feature.REMEMBER_AREA,
                Feature.STATS
        };

        int y = top;

        for (Feature feature : features) {
            String name = featureName(feature);

            addRenderableWidget(Button.builder(
                    Component.literal(
                            name + ": " +
                            (cfg.isEnabled(feature) ? "ON" : "OFF")),
                    b -> {
                        cfg.toggle(feature);
                        cfg.save();
                        init();
                    })
                    .bounds(left + 20, y, 320, 25)
                    .build());

            y += 34;
        }
    }

    private void createRanges(int left, int top) {
        AfkConfig cfg = AfkConfig.get();

        createRange(left, top, "Wykrywanie farm",
                "detection", cfg.detectionRadius, 1, 128);

        createRange(left, top + 48, "Niszczenie dyń",
                "mining", cfg.miningRadius, 1, 6);

        createRange(left, top + 96, "Zbieranie dyń",
                "collection", cfg.collectionRadius, 1, 64);

        createRange(left, top + 144, "Sadzenie dyń",
                "planting", cfg.plantingRadius, 1, 6);
    }

    private void createRange(
            int left,
            int top,
            String name,
            String type,
            int value,
            int min,
            int max
    ) {
        int x = left + 20;

        addRenderableWidget(Button.builder(
                Component.literal(name + ": " + value),
                b -> {}
        ).bounds(x, top, 210, 25).build());

        addRenderableWidget(Button.builder(
                Component.literal("-"),
                b -> {
                    AfkConfig cfg = AfkConfig.get();
                    cfg.setRadius(type, value - 1);
                    cfg.save();
                    init();
                })
                .bounds(x + 220, top, 45, 25)
                .build());

        addRenderableWidget(Button.builder(
                Component.literal("+"),
                b -> {
                    AfkConfig cfg = AfkConfig.get();
                    cfg.setRadius(type, value + 1);
                    cfg.save();
                    init();
                })
                .bounds(x + 270, top, 45, 25)
                .build());
    }

    private void createStats(int left, int top) {
        Stats stats = AfkConfig.get().session;

        addRenderableWidget(Button.builder(
                Component.literal("ZEBRANE DYŃ: " + stats.collected),
                b -> {}
        ).bounds(left + 30, top, 300, 28).build());

        addRenderableWidget(Button.builder(
                Component.literal("ZNISZCZONE BLOKI: " + stats.mined),
                b -> {}
        ).bounds(left + 30, top + 40, 300, 28).build());

        addRenderableWidget(Button.builder(
                Component.literal("POSADZONE DYŃ: " + stats.placed),
                b -> {}
        ).bounds(left + 30, top + 80, 300, 28).build());

        addRenderableWidget(Button.builder(
                Component.literal("WYCZYŚĆ STATYSTYKI"),
                b -> {
                    AfkConfig.get().session.reset();
                    AfkConfig.get().save();
                    init();
                })
                .bounds(left + 30, top + 125, 300, 25)
                .build());
    }

    private String featureName(Feature feature) {
        return switch (feature) {
            case AUTO_MINE -> "Automatyczne niszczenie dojrzałych dyń";
            case AUTO_PLACE -> "Automatyczne sadzenie";
            case AUTO_TOOL -> "Automatyczny dobór narzędzia";
            case AUTO_COLLECT -> "Automatyczne zbieranie";
            case AUTO_DETECT -> "Wykrywanie farm";
            case REMEMBER_AREA -> "Zapamiętywanie obszarów";
            case STATS -> "Statystyki";
            default -> feature.name();
        };
    }

    @Override
    public void render(
            GuiGraphics graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        renderBackground(graphics, mouseX, mouseY, partialTick);

        graphics.fill(0, 0, width, height, 0xE9080512);

        int center = width / 2;

        graphics.fill(
                center - 185, 20,
                center + 185, height - 15,
                DARK
        );

        graphics.fill(
                center - 185, 20,
                center + 185, 23,
                PURPLE
        );

        graphics.drawCenteredString(
                font,
                "AFKPUMPKIN",
                center,
                12,
                PURPLE
        );

        graphics.drawCenteredString(
                font,
                "NOWOCZESNY PANEL STEROWANIA",
                center,
                25,
                GREY
        );

        graphics.drawCenteredString(
                font,
                tab,
                center,
                58,
                WHITE
        );

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        AfkConfig.get().save();

        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
