# AFK Pumpkin (Fabric, Minecraft Java 1.21.11)

Mod kliencki: automatyczna farma dyń z menu w stylu czarno-fioletowym (klawisz **G**).

## Budowanie JAR-a
Wymagane: **JDK 21** i dostęp do internetu (Gradle pobierze Fabric Loom i Minecrafta).

    ./gradlew build            # Linux / macOS
    gradlew.bat build          # Windows

Gotowy plik: `build/libs/AfkPumpkin-1.0.0.jar` → wrzuć do `.minecraft/mods`
(wymaga też **Fabric Loader ≥ 0.20.1** i **Fabric API** dla 1.21.11).
Pliki `*-dev.jar` ani `*-sources.jar` nie są do instalacji.

Alternatywa bez lokalnego Javy: wrzuć folder na GitHub – workflow `.github/workflows/build.yml`
zbuduje JAR, a znajdziesz go w zakładce Actions → Artifacts.

## Funkcje (każda ma własny przełącznik w menu)
Kopanie dyń · Przerabianie nożycami · Stawianie dyń · Wybór narzędzi · Zbieranie dyń ·
Wykrywanie farm · Zapamiętany obszar · Statystyki · główny włącznik.

Siekiera, nożyce i dynie muszą być na pasku szybkiego dostępu (hotbar).
Ustawienia, obszary i statystyki: `config/afkpumpkin.json`.

## Komendy
- `/repair` – czyści zablokowany stan modułu, zwalnia klawisze, pokazuje wytrzymałość narzędzi
- `/afkpumpkin` – otwiera menu · `/afkpumpkin toggle` · `/afkpumpkin stats`
- `/afkpumpkin area set [promień]` · `/afkpumpkin area clear`

Uwaga: automatyzacja może być zabroniona regulaminem serwera. Mod sam się wyłącza przy zdrowiu < 3 serca.
