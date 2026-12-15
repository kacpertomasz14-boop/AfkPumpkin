package pl.afkpumpkin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class AfkPumpkinScreen extends Screen {
    private static final int PANEL_WIDTH = 340;
    private static final int PANEL_HEIGHT = 230;
    private static final int ROW_HEIGHT = 34;
    private static final int ROW_GAP = 6;

    private final Screen parent;
    private final List<FeatureEntry> entries = new ArrayList<>();

    private int panelX;
    private int panelY;
    private int listTop;
    private int listBottom;

    private double scrollOffset = 0.0;
    private boolean draggingScrollbar = false;
    private double dragStartMouseY = 0.0;
    private double dragStartScroll = 0.0;

    public AfkPumpkinScreen(Screen parent) {
        super(Text.literal("AFK Pumpkin — Panel sterowania"));
        this.parent = parent;
        loadEntries();
    }

    private void loadEntries() {
        entries.clear();
        // Podłącz tutaj realne pola z AfkConfig / Feature (np. config.autoHarvest, feature.isEnabled())
        entries.add(new FeatureEntry("Auto Zbiory Dyni", "Automatycznie zbiera dojrzałe dynie w zasięgu", true));
        entries.add(new FeatureEntry("Auto Sadzenie", "Uzupełnia puste łodygi i nasiona", true));
        entries.add(new FeatureEntry("Auto Naprawa Narzędzia", "Zmienia narzędzie przed zniszczeniem", false));
        entries.add(new FeatureEntry("AFK Anti-Kick", "Zapobiega rozłączeniu za bezczynność", true));
        entries.add(new FeatureEntry("Ukryj Cząsteczki", "Poprawia FPS podczas długiego AFK", false));
        entries.add(new FeatureEntry("Auto Magazyn", "Odkłada plony do pobliskich skrzyń", false));
        entries.add(new FeatureEntry("Powiadomienie Dźwiękowe", "Gra dźwięk przy pełnym ekwipunku", true));
    }

    @Override
    protected void init() {
        this.panelX = (this.width - PANEL_WIDTH) / 2;
        this.panelY = (this.height - PANEL_HEIGHT) / 2;
        this.listTop = this.panelY + 38;
        this.listBottom = this.panelY + PANEL_HEIGHT - 14;
        clampScroll();
    }

    private int getTotalContentHeight() {
        if (entries.isEmpty()) return 0;
        return entries.size() * ROW_HEIGHT + (entries.size() - 1) * ROW_GAP;
    }

    private int getVisibleHeight() {
        return Math.max(1, this.listBottom - this.listTop);
    }

    private int getMaxScroll() {
        return Math.max(0, getTotalContentHeight() - getVisibleHeight());
    }

    private void clampScroll() {
        this.scrollOffset = MathHelper.clamp(this.scrollOffset, 0.0, getMaxScroll());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // Przyciemnione tło za panelem
        context.fill(0, 0, this.width, this.height, 0x99000000);

        // Główny panel (ciemny grafit + pomarańczowy akcent dyni)
        context.fill(panelX - 2, panelY - 2, panelX + PANEL_WIDTH + 2, panelY + PANEL_HEIGHT + 2, 0xFFFF8C1A);
        context.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + PANEL_HEIGHT, 0xFF14161C);
        context.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + 30, 0xFF1E222B);

        // Ikona dyni po lewej w nagłówku + tytuł
        drawPumpkinBadge(context, panelX + 10, panelY + 7);
        context.drawTextWithShadow(this.textRenderer, this.title, panelX + 32, panelY + 11, 0xFFF5F7FA);

        String activeCountText = countEnabled() + "/" + entries.size() + " aktywne";
        int badgeWidth = this.textRenderer.getWidth(activeCountText) + 12;
        int badgeX = panelX + PANEL_WIDTH - badgeWidth - 10;
        context.fill(badgeX, panelY + 7, badgeX + badgeWidth, panelY + 23, 0xFF2A3140);
        context.drawTextWithShadow(this.textRenderer, activeCountText, badgeX + 6, panelY + 11, 0xFFFFA94D);

        // Obszar listy z przycinaniem (scissor), aby karty nie wystawały poza ramkę
        int listLeft = panelX + 10;
        int listRight = panelX + PANEL_WIDTH - 20;
        context.enableScissor(listLeft, listTop, listRight, listBottom);

        int y = listTop - (int) Math.round(scrollOffset);
        for (FeatureEntry entry : entries) {
            if (y + ROW_HEIGHT >= listTop && y <= listBottom) {
                boolean hovered = mouseX >= listLeft && mouseX <= listRight && mouseY >= y && mouseY <= y + ROW_HEIGHT;
                drawFeatureCard(context, entry, listLeft, y, listRight - listLeft, ROW_HEIGHT, hovered);
            }
            y += ROW_HEIGHT + ROW_GAP;
        }

        context.disableScissor();

        // Suwak (scrollbar) po prawej stronie listy
        drawScrollbar(context, panelX + PANEL_WIDTH - 13, listTop, listBottom - listTop, mouseX, mouseY);

        super.render(context, mouseX, mouseY, delta);
    }

    private void drawFeatureCard(DrawContext context, FeatureEntry entry, int x, int y, int width, int height, boolean hovered) {
        int bgColor = entry.enabled ? 0xFF1D2430 : 0xFF181B22;
        if (hovered) {
            bgColor = entry.enabled ? 0xFF242D3C : 0xFF20242E;
        }

        int accentColor = entry.enabled ? 0xFF2ECC71 : 0xFF5C6370;
        context.fill(x, y, x + width, y + height, bgColor);
        context.fill(x, y, x + 3, y + height, accentColor);

        // Nazwa i krótki opis funkcji
        context.drawTextWithShadow(this.textRenderer, Text.literal(entry.name), x + 10, y + 6, 0xFFFFFFFF);
        context.drawTextWithShadow(this.textRenderer, Text.literal(entry.description), x + 10, y + 19, 0xFF9AA4B2);

        // Przełącznik ON/OFF z ikoną stanu po prawej stronie karty
        int pillW = 44;
        int pillH = 18;
        int pillX = x + width - pillW - 8;
        int pillY = y + (height - pillH) / 2;

        int pillBg = entry.enabled ? 0xFF1E7E46 : 0xFF3A3F4B;
        int knobBg = entry.enabled ? 0xFFE8FFF1 : 0xFFD0D5DD;
        int knobX = entry.enabled ? (pillX + pillW - 15) : (pillX + 3);

        context.fill(pillX, pillY, pillX + pillW, pillY + pillH, pillBg);
        context.fill(knobX, pillY + 3, knobX + 12, pillY + pillH - 3, knobBg);

        String iconText = entry.enabled ? "✓" : "✕";
        int iconX = entry.enabled ? (pillX + 6) : (pillX + pillW - 13);
        int iconColor = entry.enabled ? 0xFF9CFFBE : 0xFFAEB6C2;
        context.drawTextWithShadow(this.textRenderer, Text.literal(iconText), iconX, pillY + 5, iconColor);
    }

    private void drawScrollbar(DrawContext context, int x, int top, int height, int mouseX, int mouseY) {
        context.fill(x, top, x + 5, top + height, 0xFF202530);

        int maxScroll = getMaxScroll();
        if (maxScroll <= 0) {
            context.fill(x, top, x + 5, top + height, 0xFF3A4254);
            return;
        }

        int thumbHeight = Math.max(24, (int) ((double) height * height / getTotalContentHeight()));
        int thumbTop = top + (int) ((scrollOffset / maxScroll) * (height - thumbHeight));
        boolean hovered = mouseX >= x - 2 && mouseX <= x + 7 && mouseY >= thumbTop && mouseY <= thumbTop + thumbHeight;

        int thumbColor = (draggingScrollbar || hovered) ? 0xFFFF9F43 : 0xFF6B778D;
        context.fill(x, thumbTop, x + 5, thumbTop + thumbHeight, thumbColor);
    }

    private void drawPumpkinBadge(DrawContext context, int x, int y) {
        context.fill(x + 6, y - 3, x + 10, y + 1, 0xFF4CAF50); // ogonek
        context.fill(x, y + 1, x + 16, y + 15, 0xFFFF7A00); // korpus dyni
        context.fill(x + 4, y + 1, x + 6, y + 15, 0xFFE06200);
        context.fill(x + 10, y + 1, x + 12, y + 15, 0xFFE06200);
    }

    private int countEnabled() {
        int count = 0;
        for (FeatureEntry entry : entries) {
            if (entry.enabled) count++;
        }
        return count;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (getMaxScroll() > 0) {
            this.scrollOffset -= verticalAmount * 24.0;
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int trackX = panelX + PANEL_WIDTH - 13;
            int trackHeight = listBottom - listTop;
            int maxScroll = getMaxScroll();

            if (maxScroll > 0) {
                int thumbHeight = Math.max(24, (int) ((double) trackHeight * trackHeight / getTotalContentHeight()));
                int thumbTop = listTop + (int) ((scrollOffset / maxScroll) * (trackHeight - thumbHeight));

                // Kliknięcie na suwak — rozpoczęcie przeciągania
                if (mouseX >= trackX - 2 && mouseX <= trackX + 7 && mouseY >= thumbTop && mouseY <= thumbTop + thumbHeight) {
                    this.draggingScrollbar = true;
                    this.dragStartMouseY = mouseY;
                    this.dragStartScroll = this.scrollOffset;
                    return true;
                }

                // Kliknięcie powyżej/poniżej suwaka — skok na pozycję
                if (mouseX >= trackX - 2 && mouseX <= trackX + 7 && mouseY >= listTop && mouseY <= listBottom) {
                    double ratio = MathHelper.clamp((mouseY - listTop) / trackHeight, 0.0, 1.0);
                    this.scrollOffset = ratio * maxScroll;
                    clampScroll();
                    return true;
                }
            }

            // Kliknięcie karty — przełączenie stanu ON/OFF
            int listLeft = panelX + 10;
            int listRight = panelX + PANEL_WIDTH - 20;
            if (mouseX >= listLeft && mouseX <= listRight && mouseY >= listTop && mouseY <= listBottom) {
                int y = listTop - (int) Math.round(scrollOffset);
                for (FeatureEntry entry : entries) {
                    if (mouseY >= y && mouseY <= y + ROW_HEIGHT) {
                        entry.enabled = !entry.enabled;
                        return true;
                    }
                    y += ROW_HEIGHT + ROW_GAP;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (this.draggingScrollbar && button == 0) {
            int trackHeight = listBottom - listTop;
            int maxScroll = getMaxScroll();
            int thumbHeight = Math.max(24, (int) ((double) trackHeight * trackHeight / getTotalContentHeight()));
            int travelRange = Math.max(1, trackHeight - thumbHeight);

            double deltaPixels = mouseY - this.dragStartMouseY;
            this.scrollOffset = this.dragStartScroll + (deltaPixels / travelRange) * maxScroll;
            clampScroll();
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.draggingScrollbar) {
            this.draggingScrollbar = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && this.client != null) {
            this.client.setScreen(this.parent);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private static final class FeatureEntry {
        final String name;
        final String description;
        boolean enabled;

        FeatureEntry(String name, String description, boolean enabled) {
            this.name = name;
            this.description = description;
            this.enabled = enabled;
        }
    }
}
