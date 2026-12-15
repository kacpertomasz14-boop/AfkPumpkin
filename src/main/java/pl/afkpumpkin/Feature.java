
package pl.afkpumpkin;

/**
 * Lista funkcji moda AfkPumpkin.
 * Każda funkcja posiada własny przełącznik.
 */
public enum Feature {

    ENABLED(
            "AFK Pumpkin",
            "Główny włącznik całego modu",
            false
    ),

    AUTO_MINE(
            "Niszczenie dyń",
            "Automatycznie niszczy dojrzałe dynie",
            true
    ),

    AUTO_PLACE(
            "Sadzenie dyń",
            "Automatycznie sadzi dynie w zapamiętanych polach",
            false
    ),

    AUTO_TOOL(
            "Automatyczny wybór narzędzi",
            "Automatycznie wybiera odpowiednie narzędzie",
            true
    ),

    AUTO_COLLECT(
            "Zbieranie dyń",
            "Automatycznie podchodzi do wypadających dyń",
            true
    ),

    AUTO_DETECT(
            "Wykrywanie farm",
            "Automatycznie wyszukuje farmy dyń",
            true
    ),

    REMEMBER_AREA(
            "Zapamiętywanie farm",
            "Zapisuje obszar farmy dla danego świata",
            true
    ),

    STATS(
            "Statystyki",
            "Zlicza wykopane, zebrane i posadzone dynie",
            true
    ),

    /*
     * Tymczasowa zgodność ze starszym AfkEngine.
     * Usuniemy tę funkcję po podmianie silnika.
     */
    AUTO_SHEAR(
            "Nieaktywne nożyce",
            "Funkcja wycofana",
            false
    );

    public final String title;
    public final String description;
    public final boolean defaultValue;

    Feature(
            String title,
            String description,
            boolean defaultValue
    ) {
        this.title = title;
        this.description = description;
        this.defaultValue = defaultValue;
    }
}
