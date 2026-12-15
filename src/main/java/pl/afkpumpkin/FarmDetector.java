
package pl.afkpumpkin;

import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Ulepszone wykrywanie farm dyń.
 * Maksymalny promień wyszukiwania: 128 bloków.
 */
public final class FarmDetector {

    public static final int RADIUS_XZ = 128;
    public static final int RADIUS_Y = 6;
    public static final int MARGIN = 3;
    public static final int MAX_RADIUS = 128;

    private static final long MAX_SCAN_VOLUME = 1_000_000L;

    private FarmDetector() {
    }

    /**
     * Sprawdza, czy blok jest łodygą dyni.
     */
    public static boolean isStem(BlockState state) {
        return state.is(Blocks.PUMPKIN_STEM)
                || state.is(Blocks.ATTACHED_PUMPKIN_STEM);
    }

    /**
     * Skanowanie z domyślnym promieniem.
     */
    public static AreaData scan(
            ClientLevel level,
            BlockPos center
    ) {
        return scan(level, center, RADIUS_XZ);
    }

    /**
     * Wykrywa farmę dyń w określonym promieniu.
     * Skanuje wyłącznie już załadowane chunki.
     */
    public static AreaData scan(
            ClientLevel level,
            BlockPos center,
            int radius
    ) {
        if (level == null || center == null) {
            return null;
        }

        radius = Math.max(1, Math.min(MAX_RADIUS, radius));

        int verticalRadius = Math.max(
                2,
                Math.min(RADIUS_Y, radius / 3)
        );

        int centerX = center.getX();
        int centerY = center.getY();
        int centerZ = center.getZ();

        int minWorldY = level.getMinY();
        int maxWorldY = level.getMaxY() - 1;

        int startY = Math.max(
                minWorldY,
                centerY - verticalRadius
        );

        int endY = Math.min(
                maxWorldY,
                centerY + verticalRadius
        );

        long horizontalArea =
                (long) (radius * 2 + 1)
                        * (radius * 2 + 1);

        long verticalHeight = endY - startY + 1L;

        if (horizontalArea * verticalHeight > MAX_SCAN_VOLUME) {
            return null;
        }

        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;

        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;

        int stems = 0;
        int pumpkins = 0;
        int carvedPumpkins = 0;

        Set<Long> slots = new LinkedHashSet<>();

        BlockPos.MutableBlockPos pos =
                new BlockPos.MutableBlockPos();

        int radiusSquared = radius * radius;

        for (int x = centerX - radius;
             x <= centerX + radius;
             x++) {

            int dx = x - centerX;

            for (int z = centerZ - radius;
                 z <= centerZ + radius;
                 z++) {

                int dz = z - centerZ;

                // Ograniczenie skanowania do koła.
                if (dx * dx + dz * dz > radiusSquared) {
                    continue;
                }

                for (int y = startY; y <= endY; y++) {

                    pos.set(x, y, z);

                    // Nie ładujemy nowych chunków.
                    if (!level.hasChunkAt(pos)) {
                        continue;
                    }

                    BlockState state = level.getBlockState(pos);

                    boolean stem = isStem(state);
                    boolean pumpkin = state.is(Blocks.PUMPKIN);
                    boolean carved = state.is(Blocks.CARVED_PUMPKIN);

                    if (!stem && !pumpkin && !carved) {
                        continue;
                    }

                    if (stem) {
                        stems++;
                    }

                    if (pumpkin) {
                        pumpkins++;

                        if (slots.size() < AreaData.MAX_SLOTS) {
                            slots.add(pos.asLong());
                        }
                    }

                    if (carved) {
                        carvedPumpkins++;
                    }

                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    minZ = Math.min(minZ, z);

                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                    maxZ = Math.max(maxZ, z);
                }
            }
        }

        int totalPumpkins = pumpkins + carvedPumpkins;
        int totalBlocks = stems + totalPumpkins;

        if (totalBlocks == 0) {
            return null;
        }

        // Rozpoznawanie farmy.
        boolean isFarm =
                (stems >= 2 && totalBlocks >= 4)
                        || (stems >= 1 && pumpkins >= 5)
                        || pumpkins >= 8;

        if (!isFarm) {
            return null;
        }

        AreaData area = new AreaData(
                minX - MARGIN,
                Math.max(minWorldY, minY - 2),
                minZ - MARGIN,
                maxX + MARGIN,
                Math.min(maxWorldY, maxY + 2),
                maxZ + MARGIN
        );

        area.slots = slots;

        return area;
    }

    /**
     * Uzupełnia zapisane miejsca z dyniami.
     */
    public static void collectSlots(
            ClientLevel level,
            AreaData area
    ) {
        if (level == null || area == null) {
            return;
        }

        if (area.slots == null) {
            area.slots = new LinkedHashSet<>();
        }

        long volume =
                (long) area.sizeX()
                        * area.sizeY()
                        * area.sizeZ();

        // Ochrona przed zbyt dużym skanowaniem.
        if (volume <= 0 || volume > 200_000) {
            return;
        }

        BlockPos.MutableBlockPos pos =
                new BlockPos.MutableBlockPos();

        for (int x = area.minX; x <= area.maxX; x++) {
            for (int z = area.minZ; z <= area.maxZ; z++) {
                for (int y = area.minY; y <= area.maxY; y++) {

                    if (area.slots.size() >= AreaData.MAX_SLOTS) {
                        return;
                    }

                    pos.set(x, y, z);

                    if (!level.hasChunkAt(pos)) {
                        continue;
                    }

                    BlockState state = level.getBlockState(pos);

                    if (state.is(Blocks.PUMPKIN)) {
                        area.addSlot(pos);
                    }
                }
            }
        }
    }
}
