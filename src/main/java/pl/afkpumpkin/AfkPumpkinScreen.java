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

/** Menu moda: czarno-fioletowy, w pełni rysowany ręcznie. */
public final class AfkPumpkinScreen extends Screen {
	// Paleta (ARGB)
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

	private static final int ROW_H = 27;
	private static final int LEFT_W = 258;

	private int px, py, pw, ph;
	private final List<Feature> rows = new ArrayList<>();

	private static final class Button {
		final int x, y, w, h;
		final String label;
		final Runnable action;

		Button(int x, int y, int w, int h, String label, Runnable action) {
			this.x = x;
			this.y = y;
			this.w = w;
			this.h = h;
			this.label = label;
			this.action = action;
		}
	}

	private final List<Button> buttons = new ArrayList<>();

	public AfkPumpkinScreen() {
		super(Component.literal("AFK Pumpkin"));
		for (Feature f : Feature.values()) {
			if (f != Feature.ENABLED) {
				rows.add(f);
			}
		}
	}

	@Override
	protected void init() {
		pw = Math.min(480, this.width - 16);
		ph = 304;
		px = (this.width - pw) / 2;
		py = Math.max(4, (this.height - ph) / 2);

		buttons.clear();
		int rx = px + 14 + LEFT_W + 12;
		int rw = pw - (rx - px) - 14;
		int by = py + ph - 14 - 3 * 22;
		buttons.add(new Button(rx, by, rw, 18, "Zapamiętaj obszar wokół mnie", () -> {
			AfkEngine.INSTANCE.setAreaAroundPlayer(Minecraft.getInstance(), AfkConfig.get().areaRadius);
		}));
		buttons.add(new Button(rx, by + 22, rw, 18, "Wyczyść obszar farmy", () -> {
			AfkEngine.INSTANCE.clearArea(Minecraft.getInstance());
		}));
		buttons.add(new Button(rx, by + 44, rw, 18, "Resetuj statystyki sesji", () -> {
			AfkConfig.get().session.reset();
			AfkConfig.get().activeTicks = 0;
		}));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void removed() {
		AfkConfig.get().save();
	}

	// ----------------------------------------------------------------- input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0) {
			double mx = event.x();
			double my = event.y();
			AfkConfig cfg = AfkConfig.get();

			if (hit(mx, my, masterX(), py + 12, 62, 18)) {
				cfg.toggle(Feature.ENABLED);
				return true;
			}
			int rowY = py + 44;
			for (Feature f : rows) {
				if (hit(mx, my, px + 14, rowY, LEFT_W, ROW_H - 3)) {
					cfg.toggle(f);
					return true;
				}
				rowY += ROW_H;
			}
			for (Button b : buttons) {
				if (hit(mx, my, b.x, b.y, b.w, b.h)) {
					b.action.run();
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == GLFW.GLFW_KEY_G) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	private static boolean hit(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private int masterX() {
		return px + pw - 14 - 62;
	}

	// ---------------------------------------------------------------- render

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		AfkConfig cfg = AfkConfig.get();
		g.fill(0, 0, this.width, this.height, C_DIM);

		// Panel + obramowanie
		g.fill(px - 1, py - 1, px + pw + 1, py + ph + 1, C_BORDER);
		g.fill(px, py, px + pw, py + ph, C_PANEL);
		g.fillGradient(px, py, px + pw, py + 38, 0xFF2A1250, C_PANEL);
		g.fill(px, py + 38, px + pw, py + 39, C_ACCENT_DARK);

		// Nagłówek
		g.drawString(this.font, "AFK PUMPKIN", px + 14, py + 10, C_ACCENT, true);
		g.drawString(this.font, "Automatyczna farma dyń  •  klawisz G", px + 14, py + 22, C_MUTED, false);

		// Główny przełącznik
		boolean on = cfg.isEnabled(Feature.ENABLED);
		int mx = masterX();
		boolean mHover = hit(mouseX, mouseY, mx, py + 12, 62, 18);
		g.fill(mx - 1, py + 11, mx + 63, py + 31, on ? C_ACCENT : C_BORDER);
		g.fill(mx, py + 12, mx + 62, py + 30, on ? (mHover ? 0xFF8B3FE0 : C_ACCENT_DARK) : (mHover ? C_ROW_HOVER : C_ROW));
		String ml = on ? "WŁĄCZONY" : "WYŁĄCZONY";
		g.drawString(this.font, ml, mx + 31 - this.font.width(ml) / 2, py + 17, on ? 0xFFFFFFFF : C_BAD, false);

		// Lista funkcji
		int rowY = py + 44;
		for (Feature f : rows) {
			boolean hover = hit(mouseX, mouseY, px + 14, rowY, LEFT_W, ROW_H - 3);
			boolean enabled = cfg.isEnabled(f);
			g.fill(px + 14, rowY, px + 14 + LEFT_W, rowY + ROW_H - 3, hover ? C_ROW_HOVER : C_ROW);
			g.fill(px + 14, rowY, px + 16, rowY + ROW_H - 3, enabled ? C_ACCENT : C_OFF);
			g.drawString(this.font, f.title, px + 22, rowY + 4, C_TEXT, false);
			g.drawString(this.font, fit(f.description, LEFT_W - 22 - 50), px + 22, rowY + 14, C_MUTED, false);
			drawSwitch(g, px + 14 + LEFT_W - 36, rowY + 6, enabled);
			rowY += ROW_H;
		}

		// Prawa kolumna
		int rx = px + 14 + LEFT_W + 12;
		int rw = pw - (rx - px) - 14;
		drawStats(g, cfg, rx, py + 44, rw);

		// Przyciski
		for (Button b : buttons) {
			boolean hover = hit(mouseX, mouseY, b.x, b.y, b.w, b.h);
			g.fill(b.x, b.y, b.x + b.w, b.y + b.h, C_BORDER);
			g.fill(b.x + 1, b.y + 1, b.x + b.w - 1, b.y + b.h - 1, hover ? C_ACCENT_DARK : C_PANEL_2);
			String label = fit(b.label, b.w - 8);
			g.drawString(this.font, label, b.x + b.w / 2 - this.font.width(label) / 2, b.y + 5, C_TEXT, false);
		}

		// Stopka
		g.drawString(this.font, "Wskazówka: trzymaj siekierę, nożyce i dynie na pasku szybkiego dostępu.",
				px + 14, py + ph - 12, C_MUTED, false);
	}

	private void drawSwitch(GuiGraphics g, int x, int y, boolean on) {
		g.fill(x, y, x + 26, y + 12, on ? C_ACCENT : C_OFF);
		int kx = on ? x + 15 : x + 1;
		g.fill(kx, y + 1, kx + 10, y + 11, on ? 0xFFFFFFFF : C_MUTED);
	}

	private void drawStats(GuiGraphics g, AfkConfig cfg, int x, int y, int w) {
		g.fill(x, y, x + w, y + 108, C_PANEL_2);
		g.fill(x, y, x + w, y + 1, C_ACCENT_DARK);
		g.drawString(this.font, "STATYSTYKI", x + 8, y + 6, C_ACCENT, false);

		if (!cfg.isEnabled(Feature.STATS)) {
			g.drawString(this.font, "Wyłączone", x + 8, y + 22, C_MUTED, false);
		} else {
			int c1 = x + w - 8;
			int c0 = x + w - 62;
			g.drawString(this.font, "sesja", c0 - this.font.width("sesja"), y + 20, C_MUTED, false);
			g.drawString(this.font, "razem", c1 - this.font.width("razem"), y + 20, C_MUTED, false);
			Stats s = cfg.session;
			Stats t = cfg.total;
			statRow(g, x, w, y + 32, "Wykopane", s.mined, t.mined);
			statRow(g, x, w, y + 43, "Przerobione", s.carved, t.carved);
			statRow(g, x, w, y + 54, "Postawione", s.placed, t.placed);
			statRow(g, x, w, y + 65, "Zebrane", s.collected, t.collected);

			long secs = cfg.activeTicks / 20;
			double hours = Math.max(cfg.activeTicks / 72000.0, 1.0 / 3600.0);
			long perHour = Math.round(Math.max(s.mined, s.collected) / hours);
			g.drawString(this.font, String.format("Czas: %02d:%02d:%02d", secs / 3600, (secs / 60) % 60, secs % 60),
					x + 8, y + 82, C_TEXT, false);
			g.drawString(this.font, "Tempo: " + perHour + " / h", x + 8, y + 93, C_GOOD, false);
		}

		// Obszar
		int ay = y + 114;
		g.fill(x, ay, x + w, ay + 52, C_PANEL_2);
		g.fill(x, ay, x + w, ay + 1, C_ACCENT_DARK);
		g.drawString(this.font, "OBSZAR FARMY", x + 8, ay + 6, C_ACCENT, false);
		AreaData a = AfkEngine.INSTANCE.currentArea(Minecraft.getInstance());
		if (a == null) {
			g.drawString(this.font, "Brak (wykryj lub ustaw)", x + 8, ay + 20, C_BAD, false);
		} else {
			g.drawString(this.font, a.sizeX() + " x " + a.sizeY() + " x " + a.sizeZ() + " bloków", x + 8, ay + 20,
					C_TEXT, false);
			g.drawString(this.font, "X " + a.minX + ".." + a.maxX + "  Z " + a.minZ + ".." + a.maxZ, x + 8, ay + 31,
					C_MUTED, false);
			g.drawString(this.font, "Zapamiętane pola: " + a.slotCount(), x + 8, ay + 41, C_GOOD, false);
		}
	}

	private void statRow(GuiGraphics g, int x, int w, int y, String label, long session, long total) {
		g.drawString(this.font, label, x + 8, y, C_TEXT, false);
		String a = Long.toString(session);
		String b = Long.toString(total);
		g.drawString(this.font, a, x + w - 62 - this.font.width(a), y, C_GOOD, false);
		g.drawString(this.font, b, x + w - 8 - this.font.width(b), y, C_TEXT, false);
	}

	/** Przycina tekst do zadanej szerokości w pikselach (dodaje "..."). */
	private String fit(String text, int maxWidth) {
		if (this.font.width(text) <= maxWidth) {
			return text;
		}
		String s = text;
		while (s.length() > 1 && this.font.width(s + "...") > maxWidth) {
			s = s.substring(0, s.length() - 1);
		}
		return s + "...";
	}
}
