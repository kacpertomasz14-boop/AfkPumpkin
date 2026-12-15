
package pl.afkpumpkin;

/**
 * Statystyki działania moda AfkPumpkin.
 */
public final class Stats {

    // Zebrane i zniszczone bloki
    public long mined;
    public long carved;

    // Posadzone i zebrane dynie
    public long placed;
    public long collected;

    // Dodatkowe statystyki
    public long detectedFarms;
    public long scannedBlocks;
    public long collectedItems;
    public long plantedSeeds;

    /**
     * Resetuje wszystkie statystyki.
     */
    public void reset() {
        mined = 0;
        carved = 0;
        placed = 0;
        collected = 0;

        detectedFarms = 0;
        scannedBlocks = 0;
        collectedItems = 0;
        plantedSeeds = 0;
    }

    /**
     * Zwraca sumę wszystkich zebranych dyń.
     */
    public long getTotalCollected() {
        return collected + collectedItems;
    }

    /**
     * Zwraca sumę wszystkich wykonanych działań.
     */
    public long getTotalActions() {
        return mined + carved + placed + collected;
    }
}
