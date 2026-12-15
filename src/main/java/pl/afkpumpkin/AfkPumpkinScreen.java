
package pl.afkpumpkin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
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

    public AfkPumpkinScreen(Screen parent) {
        super(Component.literal("AFK Pumpkin — Panel sterowania"));
        this.parent = parent;
        loadEntries();
    }

    private void loadEntries() {
        entries.clear();

        entries.add(new FeatureEntry(
                "Auto Zbiory Dyni",
                "Automatycznie zbiera dojrzale dynie",
                true
        ));

        entries.add(new FeatureEntry(
                "Auto Sadzenie",
                "Uzupelnia puste lodygi i nasiona",
                true
        ));

        entries.add(new FeatureEntry(
                "Auto Naprawa Narzedzia",
                "Zmienia narzedzie przed zniszczeniem",
                false
        ));

        entries.add(new FeatureEntry(
                "AFK Anti-Kick",
                "Funkcja ochrony przed bezczynnoscia",
                true
        ));

        entries.add(new FeatureEntry(
                "Ukryj Cząsteczki",
                "Ogranicza wyswietlanie czasteczek",
                false
        ));

        entries.add(new FeatureEntry(
                "Auto Magazyn",
                "Odkłada plony do pobliskich skrzyn",
                false
        ));

        entries.add(new FeatureEntry(
                "Powiadomienie Dzwiekowe",
                "Informuje o pelnym ekwipunku",
                true
        ));
    }

    @Override
    protected void init() {
        panelX = (width - PANEL_WIDTH) / 2;
        panelY = (height - PANEL_HEIGHT) / 2;

        listTop = panelY + 38;
        listBottom = panelY + PANEL_HEIGHT - 14;

        clampScroll();
    }

    private int getTotalContentHeight() {
        if (entries.isEmpty()) return 0;

        return entries.size() * ROW_HEIGHT
                + (entries.size() - 1) * ROW_GAP;
    }

    private int getVisibleHeight() {
        return Math.max(1, listBottom - listTop);
    }

    private int getMaxScroll() {
        return Math.max(
                0,
                getTotalContentHeight() - getVisibleHeight()
        );
    }

    private void clampScroll() {
        scrollOffset = Mth.clamp(
                scrollOffset,
                0.0,
                (double) getMaxScroll()
        );
    }

    @Override
    public void render(
            GuiGraphics graphics,
            int mouseX,
            int mouseY,
            float delta
    ) {

        // Tlo
        graphics.fill(
                0, 0, width, height,
                0x99000000
        );

        // Ramka panelu
        graphics.fill(
                panelX - 2,
                panelY - 2,
                panelX + PANEL_WIDTH + 2,
                panelY + PANEL_HEIGHT + 2,
                0xFFFF8C1A
        );

        // Panel
        graphics.fill(
                panelX,
                panelY,
                panelX + PANEL_WIDTH,
                panelY + PANEL_HEIGHT,
                0xFF14161C
        );

        // Naglowek
        graphics.fill(
                panelX,
                panelY,
                panelX + PANEL_WIDTH,
                panelY + 30,
                0xFF1E222B
        );

        drawPumpkinBadge(
                graphics,
                panelX + 10,
                panelY + 7
        );

        graphics.drawString(
                font,
                title,
                panelX + 32,
                panelY + 11,
                0xFFF5F7FA
        );

        // Licznik aktywnych funkcji
        String activeText =
                countEnabled() + "/" + entries.size() + " aktywne";

        int badgeWidth = font.width(activeText) + 12;

        int badgeX =
                panelX + PANEL_WIDTH - badgeWidth - 10;

        graphics.fill(
                badgeX,
                panelY + 7,
                badgeX + badgeWidth,
                panelY + 23,
                0xFF2A3140
        );

        graphics.drawString(
                font,
                activeText,
                badgeX + 6,
                panelY + 11,
                0xFFFFA94D
        );

        // Lista funkcji
        int listLeft = panelX + 10;
        int listRight = panelX + PANEL_WIDTH - 20;

        graphics.enableScissor(
                listLeft,
                listTop,
                listRight,
                listBottom
        );

        int y = listTop - (int) Math.round(scrollOffset);

        for (FeatureEntry entry : entries) {

            if (y + ROW_HEIGHT >= listTop
                    && y <= listBottom) {

                boolean hovered =
                        mouseX >= listLeft
                        && mouseX <= listRight
                        && mouseY >= y
                        && mouseY <= y + ROW_HEIGHT;

                drawFeatureCard(
                        graphics,
                        entry,
                        listLeft,
                        y,
                        listRight - listLeft,
                        ROW_HEIGHT,
                        hovered
                );
            }

            y += ROW_HEIGHT + ROW_GAP;
        }

        graphics.disableScissor();

        // Pasek przewijania
        drawScrollbar(
                graphics,
                panelX + PANEL_WIDTH - 13,
                listTop,
                listBottom - listTop,
                mouseX,
                mouseY
        );

        super.render(graphics, mouseX, mouseY, delta);
    }

    private void drawFeatureCard(
            GuiGraphics graphics,
            FeatureEntry entry,
            int x,
            int y,
            int cardWidth,
            int cardHeight,
            boolean hovered
    ) {

        int bgColor = entry.enabled
                ? 0xFF1D2430
                : 0xFF181B22;

        if (hovered) {
            bgColor = entry.enabled
                    ? 0xFF242D3C
                    : 0xFF20242E;
        }

        int accentColor = entry.enabled
                ? 0xFF2ECC71
                : 0xFF5C6370;

        graphics.fill(
                x, y,
                x + cardWidth,
                y + cardHeight,
                bgColor
        );

        graphics.fill(
                x, y,
                x + 3,
                y + cardHeight,
                accentColor
        );

        // Nazwa
        graphics.drawString(
                font,
                Component.literal(entry.name),
                x + 10,
                y + 6,
                0xFFFFFFFF
        );

        // Opis
        graphics.drawString(
                font,
                Component.literal(entry.description),
                x + 10,
                y + 19,
                0xFF9AA4B2
        );

        // Przelacznik
        int pillW = 44;
        int pillH = 18;

        int pillX = x + cardWidth - pillW - 8;
        int pillY = y + (cardHeight - pillH) / 2;

        int pillBg = entry.enabled
                ? 0xFF1E7E46
                : 0xFF3A3F4B;

        int knobBg = entry.enabled
                ? 0xFFE8FFF1
                : 0xFFD0D5DD;

        int knobX = entry.enabled
                ? pillX + pillW - 15
                : pillX + 3;

        graphics.fill(
                pillX,
                pillY,
                pillX + pillW,
                pillY + pillH,
                pillBg
        );

        graphics.fill(
                knobX,
                pillY + 3,
                knobX + 12,
                pillY + pillH - 3,
                knobBg
        );

        String icon = entry.enabled ? "✓" : "✕";

        int iconX = entry.enabled
                ? pillX + 6
                : pillX + pillW - 13;

        graphics.drawString(
                font,
                Component.literal(icon),
                iconX,
                pillY + 5,
                entry.enabled
                        ? 0xFF9CFFBE
                        : 0xFFAEB6C2
        );
    }

    private void drawScrollbar(
            GuiGraphics graphics,
            int x,
            int top,
            int height,
            int mouseX,
            int mouseY
    ) {

        graphics.fill(
                x, top,
                x + 5, top + height,
                0xFF202530
        );

        int maxScroll = getMaxScroll();

        if (maxScroll <= 0) {
            graphics.fill(
                    x, top,
                    x + 5, top + height,
                    0xFF3A4254
            );
            return;
        }

        int thumbHeight = Math.max(
                24,
                (int) ((double) height * height
                        / getTotalContentHeight())
        );

        int thumbTop = top + (int) (
                (scrollOffset / maxScroll)
                        * (height - thumbHeight)
        );

        boolean hovered =
                mouseX >= x - 2
                && mouseX <= x + 7
                && mouseY >= thumbTop
                && mouseY <= thumbTop + thumbHeight;

        int color = draggingScrollbar || hovered
                ? 0xFFFF9F43
                : 0xFF6B778D;

        graphics.fill(
                x,
                thumbTop,
                x + 5,
                thumbTop + thumbHeight,
                color
        );
    }

    private void drawPumpkinBadge(
            GuiGraphics graphics,
            int x,
            int y
    ) {

        // Ogonek
        graphics.fill(
                x + 6, y - 3,
                x + 10, y + 1,
                0xFF4CAF50
        );

        // Dynia
        graphics.fill(
                x, y + 1,
                x + 16, y + 15,
                0xFFFF7A00
        );

        graphics.fill(
                x + 4, y + 1,
                x + 6, y + 15,
                0xFFE06200
        );

        graphics.fill(
                x + 10, y + 1,
                x + 12, y + 15,
                0xFFE06200
        );
    }

    private int countEnabled() {
        int count = 0;

        for (FeatureEntry entry : entries) {
            if (entry.enabled) {
                count++;
            }
        }

        return count;
    }

    @Override
    public boolean mouseScrolled(
            double mouseX,
            double mouseY,
            double horizontalAmount,
            double verticalAmount
    ) {

        if (getMaxScroll() > 0) {
            scrollOffset -= verticalAmount * 24.0;
            clampScroll();
            return true;
        }

        return super.mouseScrolled(
                mouseX,
                mouseY,
                horizontalAmount,
                verticalAmount
        );
    }

    @Override
    public boolean mouseClicked(
            MouseButtonEvent click,
            boolean doubled
    ) {

        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {

            double mouseX = click.x();
            double mouseY = click.y();

            int trackX = panelX + PANEL_WIDTH - 13;
            int trackHeight = listBottom - listTop;

            int maxScroll = getMaxScroll();

            if (maxScroll > 0) {

                int thumbHeight = Math.max(
                        24,
                        (int) ((double) trackHeight * trackHeight
                                / getTotalContentHeight())
                );

                int thumbTop = listTop + (int) (
                        (scrollOffset / maxScroll)
                                * (trackHeight - thumbHeight)
                );

                // Przeciagniecie suwaka
                if (mouseX >= trackX - 2
                        && mouseX <= trackX + 7
                        && mouseY >= thumbTop
                        && mouseY <= thumbTop + thumbHeight) {

                    draggingScrollbar = true;
                    return true;
                }

                // Klikniecie na tor suwaka
                if (mouseX >= trackX - 2
                        && mouseX <= trackX + 7
                        && mouseY >= listTop
                        && mouseY <= listBottom) {

                    double ratio = Mth.clamp(
                            (mouseY - listTop) / trackHeight,
                            0.0,
                            1.0
                    );

                    scrollOffset = ratio * maxScroll;
                    clampScroll();

                    return true;
                }
            }

            // Przelaczanie funkcji
            int listLeft = panelX + 10;
            int listRight = panelX + PANEL_WIDTH - 20;

            if (mouseX >= listLeft
                    && mouseX <= listRight
                    && mouseY >= listTop
                    && mouseY <= listBottom) {

                int y = listTop - (int) Math.round(scrollOffset);

                for (FeatureEntry entry : entries) {

                    if (mouseY >= y
                            && mouseY <= y + ROW_HEIGHT) {

                        entry.enabled = !entry.enabled;
                        return true;
                    }

                    y += ROW_HEIGHT + ROW_GAP;
                }
            }
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(
            MouseButtonEvent click,
            double deltaX,
            double deltaY
    ) {

        if (draggingScrollbar
                && click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {

            int trackHeight = listBottom - listTop;
            int maxScroll = getMaxScroll();

            if (maxScroll <= 0) {
                return true;
            }

            int thumbHeight = Math.max(
                    24,
                    (int) ((double) trackHeight * trackHeight
                            / getTotalContentHeight())
            );

            int travelRange = Math.max(
                    1,
                    trackHeight - thumbHeight
            );

            scrollOffset +=
                    (deltaY / travelRange) * maxScroll;

            clampScroll();

            return true;
        }

        return super.mouseDragged(
                click,
                deltaX,
                deltaY
        );
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {

        if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
                && draggingScrollbar) {

            draggingScrollbar = false;
            return true;
        }

        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyEvent key) {

        if (key.key() == GLFW.GLFW_KEY_ESCAPE
                && minecraft != null) {

            minecraft.setScreen(parent);
            return true;
        }

        return super.keyPressed(key);
    }

    private static final class FeatureEntry {

        final String name;
        final String description;

        boolean enabled;

        FeatureEntry(
                String name,
                String description,
                boolean enabled
        ) {

            this.name = name;
            this.description = description;
            this.enabled = enabled;
        }
    }
}
