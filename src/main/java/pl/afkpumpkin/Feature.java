package pl.afkpumpkin;

/** Każda funkcja moda ma własny przełącznik. */
public enum Feature {
	ENABLED("AFK Pumpkin", "Główny włącznik modu", false),
	AUTO_MINE("Kopanie dyń", "Niszczy dynie w zasięgu rąk", true),
	AUTO_SHEAR("Przerabianie dyń", "Wycina twarze nożycami (nasiona)", false),
	AUTO_PLACE("Stawianie dyń", "Sadzi dynie w zapamiętanych polach", false),
	AUTO_TOOL("Wybór narzędzi", "Dobiera siekierę, nożyce i dynie", true),
	AUTO_COLLECT("Zbieranie dyń", "Podchodzi do wypadniętych dyń", true),
	AUTO_DETECT("Wykrywanie farm", "Skanuje okolicę w poszukiwaniu farm", true),
	REMEMBER_AREA("Zapamiętany obszar", "Zapisuje farmę dla świata/serwera", true),
	STATS("Statystyki", "Liczy wykopane i zebrane dynie", true);

	public final String title;
	public final String description;
	public final boolean defaultValue;

	Feature(String title, String description, boolean defaultValue) {
		this.title = title;
		this.description = description;
		this.defaultValue = defaultValue;
	}
}
