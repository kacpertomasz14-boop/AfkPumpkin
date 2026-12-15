
package pl.afkpumpkin;

import java.util.ArrayList;
import java.util.List;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class AfkPumpkinScreen extends Screen {

    private static final int C_DIM = 0xC0050308;
    private static final int C_PANEL = 0xFF0C0914;
    private static final int C_PANEL_2 = 0xFF141020;
    private static final int C_ROW = 0xFF181228;
    private static final int C_ROW_HOVER = 0xFF221938;
    private static final int C_BORDER = 0xFF5B21B6;
    private static final int C_ACCENT = 0xFFA855F7;
    private static final int C_ACCENT_DARK = 0xFF6D28D9;
    private static final int C_TEXT = 0xFFF3E8FF;
    private static final int C_MUTED = 0xFF8F82AB;
    private static final int C_OFF = 0xFF2B2340;
    private static final int C_GOOD = 0xFFC084FC;
    private static final int C_BAD = 0xFFF472B6;

    private static final String[] TABS = {
            "Główna", "Kamera", "Latanie",
            "Zbieranie", "Farma", "Naprawa"
    };

    private int px, py, pw, ph;
    private int selectedTab = 0;
    private int draggingSlider = -1;

    private final List<Feature> features = new ArrayList<>();

    private static final class Setting {
        final String label;
        final String key;
        final double min;
        final double max;
        final boolean integer;
        final boolean toggle;

        Setting(String label, String key) {
            this(label, key, 0, 1, false, true);
        }

        Setting(String label, String key, double min, double max, boolean integer) {
            this(label, key, min, max, integer, false);
        }

        private Setting(String label, String key, double min, double max,
                        boolean integer, boolean toggle) {
            this.label = label;
            this.key = key;
            this.min = min;
            this.max = max;
            this.integer = integer;
            this.toggle = toggle;
        }
    }

    private static final class ActionButton {
        final String label;
        final Runnable action;

        ActionButton(String label, Runnable action) {
            this.label = label;
            this.action = action;
        }
    }

    private final List<ActionButton> actions = new ArrayList<>();

    public AfkPumpkinScreen() {
        super(Component.literal("AFK Pumpkin"));

        for (Feature f : Feature.values()) {
            if (f != Feature.ENABLED) {
                features.add(f);
            }
        }

        actions.add(new ActionButton("Zapamiętaj farmę", () ->
                AfkEngine.INSTANCE.setAreaAroundPlayer(
                        Minecraft.getInstance(), AfkConfig.get().areaRadius)));

        actions.add(new ActionButton("Wyczyść farmę", () ->
                AfkEngine.INSTANCE.clearArea(Minecraft.getInstance())));

        actions.add(new ActionButton("Reset statystyk", () -> {
            AfkConfig.get().session.reset();
            AfkConfig.get().activeTicks = 0;
        }));
    }

    @Override
    protected void init() {
        pw = Math.min(640, this.width - 16);
        ph = Math.min(430, this.height - 16);

        px = (this.width - pw) / 2;
        py = (this.height - ph) / 2;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        AfkConfig.get().save();
    }

    private static boolean hit(double mx, double my,
                               int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) {
            return super.mouseClicked(event, doubleClick);
        }

        double mx = event.x();
        double my = event.y();

        // Główny przełącznik moda.
        int masterX = px + pw - 100;

        if (hit(mx, my, masterX, py + 11, 86, 20)) {
            AfkConfig.get().toggle(Feature.ENABLED);
            return true;
        }

        // Zakładki.
        int tabY = py + 45;
        int tabW = (pw - 28) / TABS.length;

        for (int i = 0; i < TABS.length; i++) {
            int tx = px + 14 + i * tabW;

            if (hit(mx, my, tx, tabY, tabW - 3, 25)) {
                selectedTab = i;
                draggingSlider = -1;
                return true;
            }
        }

        // Główna zakładka.
        if (selectedTab == 0) {
            int featureX = px + 285;
            int featureY = py + 91;
            int rowH = 25;
            int featureW = pw - 299;

            for (Feature f : features) {
                if (hit(mx, my, featureX, featureY, featureW, 21)) {
                    AfkConfig.get().toggle(f);
                    return true;
                }
                featureY += rowH;
            }

            int buttonY = py + ph - 37;
            int buttonW = (pw - 40) / 3;

            for (int i = 0; i < actions.size(); i++) {
                int bx = px + 14 + i * (buttonW + 6);

                if (hit(mx, my, bx, buttonY, buttonW, 23)) {
                    actions.get(i).action.run();
                    AfkConfig.get().save();
                    return true;
                }
            }
        } else {
            List<Setting> settings = getSettings(selectedTab);
            int startY = py + 91;

            for (int i = 0; i < settings.size(); i++) {
                Setting setting = settings.get(i);
                int rowY = startY + i * 53;

                if (!hit(mx, my, px + 18, rowY, pw - 36, 47)) {
                    continue;
                }

                if (setting.toggle) {
                    setBoolean(setting.key, !getBoolean(setting.key));
                } else {
                    draggingSlider = i;
                    updateSlider(setting, mx);
                }

                AfkConfig.get().dirty = true;
                return true;
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (event.button() == 0 && draggingSlider >= 0 && selectedTab != 0) {
            List<Setting> settings = getSettings(selectedTab);

            if (draggingSlider < settings.size()) {
                updateSlider(settings.get(draggingSlider), event.x());
                AfkConfig.get().dirty = true;
                return true;
            }
        }

        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == 0) {
            draggingSlider = -1;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_G ||
                event.key() == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }

        return super.keyPressed(event);
    }

    private List<Setting> getSettings(int tab) {
        List<Setting> list = new ArrayList<>();

        switch (tab) {
            case 1 -> {
                list.add(new Setting("Płynna kamera", "smoothCamera"));
                list.add(new Setting("Płynność kamery", "cameraSmoothness", 0.01, 1.0, false));
                list.add(new Setting("Prędkość obrotu", "cameraRotationSpeed", 0.1, 20.0, false));
                list.add(new Setting("Śledzenie dyń", "trackPumpkins"));
                list.add(new Setting("Powrót kamery", "cameraReturn"));
            }
            case 2 -> {
                list.add(new Setting("Automatyczny lot", "autoFlight"));
                list.add(new Setting("Wysokość lotu", "flightHeight", 1, 100, false));
                list.add(new Setting("Prędkość lotu", "flightSpeed", 0.1, 5.0, false));
                list.add(new Setting("Odległość od farmy", "farmDistance", 1, 32, false));
            }
            case 3 -> {
                list.add(new Setting("Promień zbierania", "collectionRadius", 1, 64, true));
                list.add(new Setting("Promień wykrywania", "detectionRadius", 1, 64, true));
                list.add(new Setting("Częstotliwość skanowania", "scanFrequency", 1, 200, true));
                list.add(new Setting("Limit zbierania", "collectionLimit", 1, 2304, true));
            }
            case 4 -> {
                list.add(new Setting("Promień obszaru farmy", "areaRadius", 1, 64, true));
                list.add(new Setting("Wykrywaj nowe dynie", "detectNewPumpkins"));
            }
            case 5 -> {
                list.add(new Setting("Automatyczna naprawa", "autoRepair"));
            }
        }

        return list;
    }

    private double getNumber(String key) {
        AfkConfig c = AfkConfig.get();

        return switch (key) {
            case "cameraSmoothness" -> c.cameraSmoothness;
            case "cameraRotationSpeed" -> c.cameraRotationSpeed;
            case "flightHeight" -> c.flightHeight;
            case "flightSpeed" -> c.flightSpeed;
            case "farmDistance" -> c.farmDistance;
            case "collectionRadius" -> c.collectionRadius;
            case "detectionRadius" -> c.detectionRadius;
            case "scanFrequency" -> c.scanFrequency;
            case "collectionLimit" -> c.collectionLimit;
            case "areaRadius" -> c.areaRadius;
            default -> 0;
        };
    }

    private void setNumber(String key, double value) {
        AfkConfig c = AfkConfig.get();

        switch (key) {
            case "cameraSmoothness" -> c.cameraSmoothness = value;
            case "cameraRotationSpeed" -> c.cameraRotationSpeed = value;
            case "flightHeight" -> c.flightHeight = value;
            case "flightSpeed" -> c.flightSpeed = value;
            case "farmDistance" -> c.farmDistance = value;
            case "collectionRadius" -> c.collectionRadius = (int) Math.round(value);
            case "detectionRadius" -> c.detectionRadius = (int) Math.round(value);
            case "scanFrequency" -> c.scanFrequency = (int) Math.round(value);
            case "collectionLimit" -> c.collectionLimit = (int) Math.round(value);
            case "areaRadius" -> c.areaRadius = (int) Math.round(value);
        }

        c.dirty = true;
    }

    private boolean getBoolean(String key) {
        AfkConfig c = AfkConfig.get();

        return switch (key) {
            case "smoothCamera" -> c.smoothCamera;
            case "trackPumpkins" -> c.trackPumpkins;
            case "cameraReturn" -> c.cameraReturn;
            case "autoFlight" -> c.autoFlight;
            case "detectNewPumpkins" -> c.detectNewPumpkins;
            case "autoRepair" -> c.autoRepair;
            default -> false;
        };
    }

    private void setBoolean(String key, boolean value) {
        AfkConfig c = AfkConfig.get();

        switch (key) {
            case "smoothCamera" -> c.smoothCamera = value;
            case "trackPumpkins" -> c.trackPumpkins = value;
            case "cameraReturn" -> c.cameraReturn = value;
            case "autoFlight" -> c.autoFlight = value;
            case "detectNewPumpkins" -> c.detectNewPumpkins = value;
            case "autoRepair" -> c.autoRepair = value;
        }

        c.dirty = true;
    }

    private void updateSlider(Setting setting, double mouseX) {
        int x = px + 30;
        int width = pw - 60;

        double percent = Math.max(0, Math.min(1, (mouseX - x) / width));
        double value = setting.min + percent * (setting.max - setting.min);

        if (setting.integer) {
            value = Math.round(value);
        }

        setNumber(setting.key, value);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        AfkConfig cfg = AfkConfig.get();

        g.fill(0, 0, width, height, C_DIM);

        // Główne okno.
        g.fill(px - 1, py - 1, px + pw + 1, py + ph + 1, C_BORDER);
        g.fill(px, py, px + pw, py + ph, C_PANEL);
        g.fillGradient(px, py, px + pw, py + 39, 0xFF2A1250, C_PANEL);
        g.fill(px, py + 39, px + pw, py + 40, C_ACCENT_DARK);

        // Nagłówek.
        g.drawString(font, "AFK PUMPKIN", px + 14, py + 9, C_ACCENT, true);
        g.drawString(font, "USTAWIENIA MODA", px + 14, py + 22, C_MUTED, false);

        boolean enabled = cfg.isEnabled(Feature.ENABLED);
        int masterX = px + pw - 100;

        g.fill(masterX, py + 11, masterX + 86, py + 31,
                enabled ? C_ACCENT_DARK : C_OFF);

        String masterText = enabled ? "WŁĄCZONY" : "WYŁĄCZONY";
        g.drawString(font, masterText,
                masterX + 43 - font.width(masterText) / 2,
                py + 17, C_TEXT, false);

        // Zakładki.
        int tabY = py + 45;
        int tabW = (pw - 28) / TABS.length;

        for (int i = 0; i < TABS.length; i++) {
            int tx = px + 14 + i * tabW;
            boolean selected = selectedTab == i;
            boolean hover = hit(mouseX, mouseY, tx, tabY, tabW - 3, 25);

            g.fill(tx, tabY, tx + tabW - 3, tabY + 25,
                    selected ? C_ACCENT_DARK : (hover ? C_ROW_HOVER : C_ROW));

            String label = TABS[i];
            g.drawString(font, label,
                    tx + (tabW - 3 - font.width(label)) / 2,
                    tabY + 8, C_TEXT, false);
        }

        // Zawartość wybranej zakładki.
        if (selectedTab == 0) {
            drawMain(g, cfg, mouseX, mouseY);
        } else {
            drawSettings(g, mouseX, mouseY);
        }

        g.drawString(font, "G lub ESC - zamknij menu",
                px + 14, py + ph - 12, C_MUTED, false);
    }

    private void drawMain(GuiGraphics g, AfkConfig cfg, int mouseX, int mouseY) {
        int statsX = px + 14;
        int statsY = py + 84;
        int statsW = 250;

        drawStats(g, cfg, statsX, statsY, statsW);

        int featureX = px + 285;
        int featureY = py + 91;
        int featureW = pw - 299;

        g.drawString(font, "FUNKCJE MODA",
                featureX, py + 77, C_ACCENT, false);

        for (Feature f : features) {
            boolean on = cfg.isEnabled(f);
            boolean hover = hit(mouseX, mouseY,
                    featureX, featureY, featureW, 21);

            g.fill(featureX, featureY,
                    featureX + featureW, featureY + 21,
                    hover ? C_ROW_HOVER : C_ROW);

            g.drawString(font, fit(f.title, featureW - 48),
                    featureX + 7, featureY + 6, C_TEXT, false);

            drawSwitch(g, featureX + featureW - 34,
                    featureY + 5, on);

            featureY += 25;
        }

        // Przyciski dolne.
        int buttonY = py + ph - 37;
        int buttonW = (pw - 40) / 3;

        for (int i = 0; i < actions.size(); i++) {
            int bx = px + 14 + i * (buttonW + 6);
            boolean hover = hit(mouseX, mouseY, bx, buttonY, buttonW, 23);

            g.fill(bx, buttonY, bx + buttonW, buttonY + 23, C_BORDER);
            g.fill(bx + 1, buttonY + 1, bx + buttonW - 1,
                    buttonY + 22, hover ? C_ACCENT_DARK : C_PANEL_2);

            String label = fit(actions.get(i).label, buttonW - 8);
            g.drawString(font, label,
                    bx + buttonW / 2 - font.width(label) / 2,
                    buttonY + 8, C_TEXT, false);
        }
    }

    private void drawSettings(GuiGraphics g, int mouseX, int mouseY) {
        List<Setting> settings = getSettings(selectedTab);

        String description = switch (selectedTab) {
            case 1 -> "Ustawienia ruchu i zachowania kamery.";
            case 2 -> "Lot działa tylko tam, gdzie gra lub serwer na niego pozwala.";
            case 3 -> "Ustawienia wyszukiwania i zbierania przedmiotów.";
            case 4 -> "Ustawienia wykrywania i zapamiętywania farmy.";
            case 5 -> "Naprawa wymaga obsługi odpowiedniej komendy przez serwer.";
            default -> "";
        };

        g.drawString(font, description, px + 20, py + 78, C_MUTED, false);

        int startY = py + 91;

        for (int i = 0; i < settings.size(); i++) {
            Setting setting = settings.get(i);
            int rowY = startY + i * 53;

            boolean hover = hit(mouseX, mouseY,
                    px + 18, rowY, pw - 36, 47);

            g.fill(px + 18, rowY, px + pw - 18, rowY + 47,
                    hover ? C_ROW_HOVER : C_ROW);

            g.fill(px + 18, rowY, px + 20, rowY + 47, C_ACCENT_DARK);

            g.drawString(font, setting.label,
                    px + 29, rowY + 7, C_TEXT, false);

            if (setting.toggle) {
                boolean on = getBoolean(setting.key);
                drawSwitch(g, px + pw - 65, rowY + 7, on);

                String state = on ? "WŁĄCZONE" : "WYŁĄCZONE";
                g.drawString(font, state,
                        px + pw - 135, rowY + 10, on ? C_GOOD : C_MUTED, false);
            } else {
                double value = getNumber(setting.key);
                String valueText = setting.integer
                        ? Integer.toString((int) Math.round(value))
                        : String.format(java.util.Locale.ROOT, "%.2f", value);

                g.drawString(font, valueText,
                        px + pw - 70 - font.width(valueText),
                        rowY + 7, C_GOOD, false);

                int sx = px + 30;
                int sw = pw - 60;
                int sy = rowY + 31;

                g.fill(sx, sy, sx + sw, sy + 4, C_OFF);

                double percent = (value - setting.min) /
                        (setting.max - setting.min);

                int knobX = sx + (int) (Math.max(0, Math.min(1, percent)) * sw);

                g.fill(sx, sy, knobX, sy + 4, C_ACCENT);
                g.fill(knobX - 4, sy - 3, knobX + 4, sy + 7, C_TEXT);
            }
        }

        if (selectedTab == 5) {
            g.drawString(font, "Komenda /repair all nie jest komendą vanilla.",
                    px + 24, py + ph - 45, C_BAD, false);
        }
    }

    private void drawSwitch(GuiGraphics g, int x, int y, boolean on) {
        g.fill(x, y, x + 26, y + 12, on ? C_ACCENT : C_OFF);
        int knobX = on ? x + 15 : x + 1;
        g.fill(knobX, y + 1, knobX + 10, y + 11,
                on ? 0xFFFFFFFF : C_MUTED);
    }

    private void drawStats(GuiGraphics g, AfkConfig cfg,
                           int x, int y, int w) {
        g.fill(x, y, x + w, y + 108, C_PANEL_2);
        g.fill(x, y, x + w, y + 1, C_ACCENT_DARK);
        g.drawString(font, "STATYSTYKI", x + 8, y + 6, C_ACCENT, false);

        if (!cfg.isEnabled(Feature.STATS)) {
            g.drawString(font, "Wyłączone", x + 8, y + 22, C_MUTED, false);
        } else {
            int c1 = x + w - 8;
            int c0 = x + w - 62;

            g.drawString(font, "sesja",
                    c0 - font.width("sesja"), y + 20, C_MUTED, false);
            g.drawString(font, "razem",
                    c1 - font.width("razem"), y + 20, C_MUTED, false);

            Stats s = cfg.session;
            Stats t = cfg.total;

            statRow(g, x, w, y + 32, "Wykopane", s.mined, t.mined);
            statRow(g, x, w, y + 43, "Przerobione", s.carved, t.carved);
            statRow(g, x, w, y + 54, "Postawione", s.placed, t.placed);
            statRow(g, x, w, y + 65, "Zebrane", s.collected, t.collected);

            long secs = cfg.activeTicks / 20;

            g.drawString(font,
                    String.format("Czas: %02d:%02d:%02d",
                            secs / 3600, (secs / 60) % 60, secs % 60),
                    x + 8, y + 82, C_TEXT, false);

            double hours = Math.max(cfg.activeTicks / 72000.0, 1.0 / 3600.0);
            long perHour = Math.round(Math.max(s.mined, s.collected) / hours);

            g.drawString(font, "Tempo: " + perHour + " / h",
                    x + 8, y + 93, C_GOOD, false);
        }

        int ay = y + 114;

        g.fill(x, ay, x + w, ay + 52, C_PANEL_2);
        g.fill(x, ay, x + w, ay + 1, C_ACCENT_DARK);

        g.drawString(font, "OBSZAR FARMY",
                x + 8, ay + 6, C_ACCENT, false);

        AreaData area = AfkEngine.INSTANCE.currentArea(Minecraft.getInstance());

        if (area == null) {
            g.drawString(font, "Brak zapisanego obszaru",
                    x + 8, ay + 20, C_BAD, false);
        } else {
            g.drawString(font,
                    area.sizeX() + " x " + area.sizeY() + " x " + area.sizeZ() + " bloków",
                    x + 8, ay + 20, C_TEXT, false);

            g.drawString(font,
                    "X " + area.minX + ".." + area.maxX +
                            "  Z " + area.minZ + ".." + area.maxZ,
                    x + 8, ay + 31, C_MUTED, false);

            g.drawString(font, "Zapamiętane pola: " + area.slotCount(),
                    x + 8, ay + 41, C_GOOD, false);
        }
    }

    private void statRow(GuiGraphics g, int x, int w, int y,
                         String label, long session, long total) {
        g.drawString(font, label, x + 8, y, C_TEXT, false);

        String a = Long.toString(session);
        String b = Long.toString(total);

        g.drawString(font, a,
                x + w - 62 - font.width(a), y, C_GOOD, false);

        g.drawString(font, b,
                x + w - 8 - font.width(b), y, C_TEXT, false);
    }

    private String fit(String text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }

        String result = text;

        while (result.length() > 1 &&
                font.width(result + "...") > maxWidth) {
            result = result.substring(0, result.length() - 1);
        }

        return result + "...";
    }
}
