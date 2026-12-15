
package pl.afkpumpkin;

import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

/**
 * Zapamiętany obszar farmy dyń oraz miejsca sadzenia.
 */
public final class AreaData {

    public static final int MAX_SLOTS = 2048;

    public int minX;
    public int minY;
    public int minZ;

    public int maxX;
    public int maxY;
    public int maxZ;

    public Set<Long> slots = new LinkedHashSet<>();

    public AreaData() {
    }

    public AreaData(
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ
    ) {
        this.minX = Math.min(minX, maxX);
        this.minY = Math.min(minY, maxY);
        this.minZ = Math.min(minZ, maxZ);

        this.maxX = Math.max(minX, maxX);
        this.maxY = Math.max(minY, maxY);
        this.maxZ = Math.max(minZ, maxZ);
    }

    private void ensure() {
        if (slots == null) {
            slots = new LinkedHashSet<>();
        }
    }

    /**
     * Sprawdza, czy blok znajduje się w farmie.
     */
    public boolean contains(BlockPos pos) {
        if (pos == null) {
            return false;
        }

        return pos.getX() >= minX && pos.getX() <= maxX
                && pos.getY() >= minY && pos.getY() <= maxY
                && pos.getZ() >= minZ && pos.getZ() <= maxZ;
    }

    /**
     * Sprawdza pozycję przedmiotu na ziemi.
     */
    public boolean contains(double x, double y, double z) {
        return Double.isFinite(x)
                && Double.isFinite(y)
                && Double.isFinite(z)
                && x >= minX && x < maxX + 1.0
                && z >= minZ && z < maxZ + 1.0
                && y >= minY - 1.0 && y <= maxY + 2.0;
    }

    /**
     * Zwraca bryłę obszaru farmy.
     */
    public AABB toAabb() {
        return new AABB(
                minX,
                minY - 1,
                minZ,
                maxX + 1,
                maxY + 2,
                maxZ + 1
        );
    }

    /**
     * Sprawdza, czy dwa obszary są blisko siebie.
     */
    public boolean isNear(AreaData other, int margin) {
        if (other == null) {
            return false;
        }

        margin = Math.max(0, margin);

        return other.minX <= maxX + margin
                && other.maxX >= minX - margin
                && other.minY <= maxY + margin
                && other.maxY >= minY - margin
                && other.minZ <= maxZ + margin
                && other.maxZ >= minZ - margin;
    }

    /**
     * Rozszerza obszar, aby zawierał drugi obszar.
     */
    public boolean include(AreaData other) {
        if (other == null) {
            return false;
        }

        ensure();

        boolean changed = false;

        if (other.minX < minX) {
            minX = other.minX;
            changed = true;
        }

        if (other.minY < minY) {
            minY = other.minY;
            changed = true;
        }

        if (other.minZ < minZ) {
            minZ = other.minZ;
            changed = true;
        }

        if (other.maxX > maxX) {
            maxX = other.maxX;
            changed = true;
        }

        if (other.maxY > maxY) {
            maxY = other.maxY;
            changed = true;
        }

        if (other.maxZ > maxZ) {
            maxZ = other.maxZ;
            changed = true;
        }

        if (other.slots != null) {
            for (Long slot : other.slots) {
                if (slots.size() >= MAX_SLOTS) {
                    break;
                }

                if (slot != null && slots.add(slot)) {
                    changed = true;
                }
            }
        }

        return changed;
    }

    /**
     * Dodaje miejsce na dynię.
     */
    public boolean addSlot(BlockPos pos) {
        if (pos == null) {
            return false;
        }

        ensure();

        if (!contains(pos) || slots.size() >= MAX_SLOTS) {
            return false;
        }

        return slots.add(pos.asLong());
    }

    /**
     * Usuwa zapamiętane miejsce.
     */
    public boolean removeSlot(BlockPos pos) {
        if (pos == null) {
            return false;
        }

        ensure();
        return slots.remove(pos.asLong());
    }

    /**
     * Sprawdza, czy miejsce jest zapamiętane.
     */
    public boolean hasSlot(BlockPos pos) {
        if (pos == null) {
            return false;
        }

        ensure();
        return slots.contains(pos.asLong());
    }

    /**
     * Liczba zapamiętanych miejsc.
     */
    public int slotCount() {
        ensure();
        return slots.size();
    }

    public int sizeX() {
        return Math.max(0, maxX - minX + 1);
    }

    public int sizeY() {
        return Math.max(0, maxY - minY + 1);
    }

    public int sizeZ() {
        return Math.max(0, maxZ - minZ + 1);
    }

    /**
     * Całkowita liczba bloków w obszarze.
     */
    public long volume() {
        return (long) sizeX() * sizeY() * sizeZ();
    }

    /**
     * Sprawdza, czy obszar jest prawidłowy.
     */
    public boolean isValid() {
        return minX <= maxX
                && minY <= maxY
                && minZ <= maxZ;
    }

    /**
     * Usuwa wszystkie zapamiętane miejsca.
     */
    public void clearSlots() {
        ensure();
        slots.clear();
    }
}
