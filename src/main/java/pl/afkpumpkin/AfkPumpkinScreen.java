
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

    private static final int TLO = 0xD905030B;
    private static final int PANEL = 0xFF100B1B;
    private static final int PANEL2 = 0xFF191229;
    private static final int PANEL3 = 0xFF211735;
    private static final int FIOLET = 0xFF9B55F5;
    private static final int FIOLET_CIEMNY = 0xFF54218D;
    private static final int TEKST = 0xFFF4EDFF;
    private static final int SZARY = 0xFFAA9BBE;
    private static final int ZIELONY = 0xFF65E6A5;
    private static final int CZERWONY = 0xFFFF789B;

    private static final String[] ZAKLADKI = {
        "Główna", "Funkcje", "Farma",
        "Statystyki", "Ustawienia", "Pomoc"
    };

    private int x, y, szer, wys;
    private int zakladka = 0;

    private final List<Feature> funkcje = new ArrayList<>();

    public AfkPumpkinScreen() {
        super(Component.literal("AFK Pumpkin"));

        for (Feature f : Feature.values()) {
            if (f != Feature.ENABLED) {
                funkcje.add(f);
            }
        }
    }

    @Override
    protected void init() {
        szer = Math.min(650, this.width - 20);
        wys = Math.min(410, this.height - 20);

        x = (this.width - szer) / 2;
        y = (this.height - wys) / 2;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        AfkConfig.get().save();
    }

    private boolean trafienie(double mx, double my,
                              int bx, int by, int bw, int bh) {
        return mx >= bx && mx <= bx + bw
            && my >= by && my <= by + bh;
    }

    private int trescX() {
        return x + 20;
    }

    private int trescY() {
        return y + 112;
    }

    private int trescSzer() {
        return szer - 40;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            double mx = event.x();
            double my = event.y();

            int tabY = y + 54;
            int tabW = (szer - 28) / ZAKLADKI.length;

            for (int i = 0; i < ZAKLADKI.length; i++) {
                int tx = x + 14 + i * tabW;

                if (trafienie(mx, my, tx, tabY, tabW - 3, 25)) {
                    zakladka = i;
                    return true;
                }
            }

            AfkConfig cfg = AfkConfig.get();

            // GŁÓWNA
            if (zakladka == 0) {
                if (trafienie(mx, my, x + szer - 150, y + 13, 132, 28)) {
                    cfg.toggle(Feature.ENABLED);
                    return true;
                }
            }

            // FUNKCJE
            if (zakladka == 1) {
                int rowY = trescY() + 5;

                for (Feature f : funkcje) {
                    if (trafienie(mx, my, trescX(), rowY,
                                  trescSzer(), 34)) {
                        cfg.toggle(f);
                        return true;
                    }

                    rowY += 42;
                }
            }

            // FARMA
            if (zakladka == 2) {
                int cy = trescY() + 190;

                if (trafienie(mx, my, trescX(), cy, 190, 30)) {
                    AfkEngine.INSTANCE.setAreaAroundPlayer(
                        Minecraft.getInstance(), cfg.areaRadius
                    );
                    return true;
                }

                if (trafienie(mx, my, trescX() + 200, cy, 150, 30)) {
                    AfkEngine.INSTANCE.clearArea(Minecraft.getInstance());
                    return true;
                }

                int ry = trescY() + 115;

                if (trafienie(mx, my, trescX() + 220, ry, 28, 28)) {
                    cfg.areaRadius = Math.max(1, cfg.areaRadius - 1);
                    cfg.dirty = true;
                    return true;
                }

                if (trafienie(mx, my, trescX() + 260, ry, 28, 28)) {
                    cfg.areaRadius = Math.min(64, cfg.areaRadius + 1);
                    cfg.dirty = true;
                    return true;
                }
            }

            // USTAWIENIA
            if (zakladka == 4) {
                if (trafienie(mx, my, trescX(), trescY() + 15,
                              trescSzer(), 35)) {
                    cfg.toggle(Feature.REMEMBER_AREA);
                    return true;
                }

                int ry = trescY() + 95;

                if (trafienie(mx, my, trescX() + 220, ry, 28, 28)) {
                    cfg.areaRadius = Math.max(1, cfg.areaRadius - 1);
                    cfg.dirty = true;
                    return true;
                }

                if (trafienie(mx, my, trescX() + 260, ry, 28, 28)) {
                    cfg.areaRadius = Math.min(64, cfg.areaRadius + 1);
                    cfg.dirty = true;
                    return true;
                }

                if (trafienie(mx, my, trescX(), trescY() + 155,
                              180, 30)) {
                    cfg.save();
                    return true;
                }

                if (trafienie(mx, my, trescX() + 190, trescY() + 155,
                              180, 30)) {
                    cfg.areaRadius = 10;
                    cfg.dirty = true;
                    return true;
                }
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_G) {
            onClose();
            return true;
        }

        return super.keyPressed(event);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        AfkConfig cfg = AfkConfig.get();

        g.fill(0, 0, width, height, TLO);

        // GŁÓWNY PANEL
        g.fill(x - 1, y - 1, x + szer + 1, y + wys + 1, FIOLET_CIEMNY);
        g.fill(x, y, x + szer, y + wys, PANEL);

        // GÓRNY NAGŁÓWEK
        g.fillGradient(x, y, x + szer, y + 47,
                       0xFF35165A, PANEL);

        g.fill(x, y + 47, x + szer, y + 48, FIOLET);

        g.drawString(font, "AFK PUMPKIN", x + 18, y + 12, FIOLET, true);
        g.drawString(font, "AUTOMATYCZNA FARMA DYŃ", x + 18, y + 27, SZARY, false);

        // GŁÓWNY PRZEŁĄCZNIK
        boolean wlaczony = cfg.isEnabled(Feature.ENABLED);

        przycisk(
            g, x + szer - 150, y + 13, 132, 28,
            wlaczony ? "MOD WŁĄCZONY" : "MOD WYŁĄCZONY",
            wlaczony
        );

        // ZAKŁADKI
        int tabW = (szer - 28) / ZAKLADKI.length;
        int tabY = y + 54;

        for (int i = 0; i < ZAKLADKI.length; i++) {
            int tx = x + 14 + i * tabW;
            boolean aktywna = zakladka == i;
            boolean hover = trafienie(mouseX, mouseY, tx, tabY, tabW - 3, 25);

            g.fill(tx, tabY, tx + tabW - 3, tabY + 25,
                   aktywna ? FIOLET_CIEMNY : (hover ? PANEL3 : PANEL2));

            if (aktywna) {
                g.fill(tx, tabY + 23, tx + tabW - 3, tabY + 25, FIOLET);
            }

            wycentruj(g, ZAKLADKI[i], tx, tabY + 9,
                      tabW - 3, aktywna ? TEKST : SZARY);
        }

        // OBSZAR TREŚCI
        g.fill(x + 12, y + 88, x + szer - 12, y + wys - 30, PANEL2);

        switch (zakladka) {
            case 0 -> rysujGlowna(g, cfg);
            case 1 -> rysujFunkcje(g, cfg, mouseX, mouseY);
            case 2 -> rysujFarma(g, cfg, mouseX, mouseY);
            case 3 -> rysujStatystyki(g, cfg);
            case 4 -> rysujUstawienia(g, cfg, mouseX, mouseY);
            case 5 -> rysujPomoc(g);
        }

        // STOPKA
        g.fill(x, y + wys - 24, x + szer, y + wys, PANEL);
        g.fill(x, y + wys - 24, x + szer, y + wys - 23, FIOLET_CIEMNY);

        g.drawString(font, "AFK PUMPKIN  •  WERSJA MODA",
                     x + 15, y + wys - 15, SZARY, false);

        String zamknij = "G / ESC - ZAMKNIJ";
        g.drawString(font, zamknij,
                     x + szer - font.width(zamknij) - 15,
                     y + wys - 15, FIOLET, false);
    }

    private void rysujGlowna(GuiGraphics g, AfkConfig cfg) {
        int cx = trescX();
        int cy = trescY();

        tytul(g, "PANEL GŁÓWNY", cx, cy);

        karta(g, cx, cy + 25, 185, 72);
        karta(g, cx + 195, cy + 25, 185, 72);
        karta(g, cx + 390, cy + 25, trescSzer() - 390, 72);

        g.drawString(font, "STATUS MODA", cx + 12, cy + 38, SZARY, false);
        g.drawString(font,
            cfg.isEnabled(Feature.ENABLED) ? "AKTYWNY" : "WYŁĄCZONY",
            cx + 12, cy + 58,
            cfg.isEnabled(Feature.ENABLED) ? ZIELONY : CZERWONY, true);

        g.drawString(font, "WYKOPANE DYŃKI", cx + 207, cy + 38, SZARY, false);
        g.drawString(font, Long.toString(cfg.session.mined),
                     cx + 207, cy + 58, TEKST, true);

        g.drawString(font, "ZEBRANE DYŃKI", cx + 402, cy + 38, SZARY, false);
        g.drawString(font, Long.toString(cfg.session.collected),
                     cx + 402, cy + 58, TEKST, true);

        tytul(g, "SZYBKIE INFORMACJE", cx, cy + 118);

        tekst(g, "• Otwieranie menu: klawisz G", cx, cy + 145);
        tekst(g, "• Ustawienia zapisują się w konfiguracji moda.", cx, cy + 163);
        tekst(g, "• Mod nie zatrzymuje gry po otwarciu menu.", cx, cy + 181);
        tekst(g, "• Pamiętaj o przedmiotach na pasku szybkiego dostępu.", cx, cy + 199);
    }

    private void rysujFunkcje(GuiGraphics g, AfkConfig cfg,
                              int mouseX, int mouseY) {
        int cx = trescX();
        int cy = trescY();

        tytul(g, "FUNKCJE MODA", cx, cy);

        int rowY = cy + 25;

        for (Feature f : funkcje) {
            boolean on = cfg.isEnabled(f);
            boolean hover = trafienie(mouseX, mouseY, cx, rowY,
                                      trescSzer(), 34);

            g.fill(cx, rowY, cx + trescSzer(), rowY + 34,
                   hover ? PANEL3 : 0xFF171020);

            g.fill(cx, rowY, cx + 3, rowY + 34, on ? FIOLET : FIOLET_CIEMNY);

            g.drawString(font, f.title, cx + 12, rowY + 5, TEKST, false);
            g.drawString(font, f.description, cx + 12, rowY + 19, SZARY, false);

            przelacznik(g, cx + trescSzer() - 70, rowY + 10, on);

            g.drawString(font, on ? "WŁ." : "WYŁ.",
                         cx + trescSzer() - 35, rowY + 12,
                         on ? ZIELONY : CZERWONY, false);

            rowY += 42;
        }
    }

    private void rysujFarma(GuiGraphics g, AfkConfig cfg,
                            int mouseX, int mouseY) {
        int cx = trescX();
        int cy = trescY();

        tytul(g, "USTAWIENIA FARMY", cx, cy);

        karta(g, cx, cy + 27, trescSzer(), 65);

        AreaData area = AfkEngine.INSTANCE.currentArea(Minecraft.getInstance());

        g.drawString(font, "ZAPAMIĘTANY OBSZAR", cx + 12, cy + 39, FIOLET, false);

        if (area == null) {
            g.drawString(font, "Nie ustawiono obszaru farmy.",
                         cx + 12, cy + 60, CZERWONY, false);
        } else {
            g.drawString(font,
                area.sizeX() + " x " + area.sizeY() + " x " + area.sizeZ() + " bloków",
                cx + 12, cy + 60, ZIELONY, false);
        }

        g.drawString(font, "PROMIEŃ WYKRYWANIA", cx, cy + 111, TEKST, false);
        g.drawString(font, "Ustawiany promień: " + cfg.areaRadius,
                     cx, cy + 130, SZARY, false);

        przycisk(g, cx + 220, cy + 115, 28, 28, "-", false);
        przycisk(g, cx + 260, cy + 115, 28, 28, "+", true);

        przycisk(g, cx, cy + 190, 190, 30,
                 "ZAPAMIĘTAJ OBSZAR", true);

        przycisk(g, cx + 200, cy + 190, 150, 30,
                 "WYCZYŚĆ OBSZAR", false);

        g.drawString(font,
            "Zapamiętywanie farmy: " +
            (cfg.isEnabled(Feature.REMEMBER_AREA) ? "WŁĄCZONE" : "WYŁĄCZONE"),
            cx, cy + 165,
            cfg.isEnabled(Feature.REMEMBER_AREA) ? ZIELONY : CZERWONY, false);
    }

    private void rysujStatystyki(GuiGraphics g, AfkConfig cfg) {
        int cx = trescX();
        int cy = trescY();

        tytul(g, "STATYSTYKI", cx, cy);

        if (!cfg.isEnabled(Feature.STATS)) {
            g.drawString(font, "Statystyki są wyłączone.",
                         cx, cy + 35, CZERWONY, false);
            return;
        }

        karta(g, cx, cy + 25, trescSzer(), 205);

        stat(g, cx, cy + 43, "Wykopane dynie",
             cfg.session.mined, cfg.total.mined);

        stat(g, cx, cy + 73, "Przerobione dynie",
             cfg.session.carved, cfg.total.carved);

        stat(g, cx, cy + 103, "Postawione dynie",
             cfg.session.placed, cfg.total.placed);

        stat(g, cx, cy + 133, "Zebrane dynie",
             cfg.session.collected, cfg.total.collected);

        long sekundy = cfg.activeTicks / 20;

        String czas = String.format("%02d:%02d:%02d",
            sekundy / 3600, (sekundy / 60) % 60, sekundy % 60);

        g.drawString(font, "Czas działania: " + czas,
                     cx + 12, cy + 185, FIOLET, false);

        przycisk(g, cx + trescSzer() - 180, cy + 240,
                 180, 28, "RESET STATYSTYK SESJI", false);
    }

    private void rysujUstawienia(GuiGraphics g, AfkConfig cfg,
                                 int mouseX, int mouseY) {
        int cx = trescX();
        int cy = trescY();

        tytul(g, "USTAWIENIA MODA", cx, cy);

        g.fill(cx, cy + 15, cx + trescSzer(), cy + 50,
               trafienie(mouseX, mouseY, cx, cy + 15,
                         trescSzer(), 35) ? PANEL3 : PANEL);

        g.drawString(font, "Zapamiętywanie obszaru farmy",
                     cx + 12, cy + 27, TEKST, false);

        przelacznik(g, cx + trescSzer() - 45, cy + 26,
                    cfg.isEnabled(Feature.REMEMBER_AREA));

        g.drawString(font, "Promień obszaru farmy", cx, cy + 75, TEKST, false);
        g.drawString(font, "Aktualna wartość: " + cfg.areaRadius,
                     cx, cy + 94, SZARY, false);

        przycisk(g, cx + 220, cy + 95, 28, 28, "-", false);
        przycisk(g, cx + 260, cy + 95, 28, 28, "+", true);

        przycisk(g, cx, cy + 155, 180, 30, "ZAPISZ USTAWIENIA", true);
        przycisk(g, cx + 190, cy + 155, 180, 30,
                 "USTAW DOMYŚLNE", false);

        g.drawString(font, "Konfiguracja: config/afkpumpkin.json",
                     cx, cy + 210, SZARY, false);
    }

    private void rysujPomoc(GuiGraphics g) {
        int cx = trescX();
        int cy = trescY();

        tytul(g, "POMOC I INFORMACJE", cx, cy);

        tekst(g, "OBSŁUGA MODA", cx, cy + 30);
        tekst(g, "• Klawisz G otwiera i zamyka menu.", cx, cy + 55);
        tekst(g, "• Kliknij zakładkę, aby przejść do jej ustawień.", cx, cy + 75);
        tekst(g, "• Kliknij przełącznik, aby włączyć lub wyłączyć funkcję.", cx, cy + 95);

        tekst(g, "WAŻNE INFORMACJE", cx, cy + 135);
        tekst(g, "• Niektóre serwery zabraniają automatyzacji.", cx, cy + 160);
        tekst(g, "• Mod nie nadaje uprawnień do latania.", cx, cy + 180);
        tekst(g, "• Komenda naprawy zależy od możliwości serwera.", cx, cy + 200);
    }

    private void stat(GuiGraphics g, int x, int y,
                      String nazwa, long sesja, long razem) {
        g.drawString(font, nazwa, x + 12, y, TEKST, false);

        String wartosc = sesja + "  /  " + razem;
        g.drawString(font, wartosc,
            x + trescSzer() - font.width(wartosc) - 12,
            y, ZIELONY, false);
    }

    private void tytul(GuiGraphics g, String napis, int x, int y) {
        g.drawString(font, napis, x, y, FIOLET, true);
    }

    private void tekst(GuiGraphics g, String napis, int x, int y) {
        g.drawString(font, napis, x, y, TEKST, false);
    }

    private void karta(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, PANEL);
        g.fill(x, y, x + w, y + 2, FIOLET_CIEMNY);
    }

    private void przelacznik(GuiGraphics g, int x, int y, boolean on) {
        g.fill(x, y, x + 27, y + 13, on ? FIOLET : 0xFF40364D);

        int kx = on ? x + 15 : x + 1;
        g.fill(kx, y + 1, kx + 11, y + 12, TEKST);
    }

    private void przycisk(GuiGraphics g, int x, int y,
                          int w, int h, String napis, boolean aktywny) {
        int kolor = aktywny ? FIOLET_CIEMNY : 0xFF38243F;

        g.fill(x, y, x + w, y + h, FIOLET);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, kolor);

        wycentruj(g, napis, x, y + (h - 8) / 2, w, TEKST);
    }

    private void wycentruj(GuiGraphics g, String napis,
                           int x, int y, int w, int kolor) {
        g.drawString(font, napis,
            x + (w - font.width(napis)) / 2,
            y, kolor, false);
    }
}
