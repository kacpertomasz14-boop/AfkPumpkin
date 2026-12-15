
package pl.afkpumpkin;

import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Wykrywanie farm dyń.
 * Maksymalny promień wyszukiwania: 128 bloków.
 */
public final class FarmDetector {

    public static final int RADIUS_XZ = 128;
    public static final int RADIUS_Y = 6;
    public static final int MARGIN = 3;
    public static final int MAX_RADIUS = 128;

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
    public static AreaData scan(ClientLevel level, BlockPos center) {
        return scan(level, center, RADIUS_XZ);
    }

    /**
     * Wykrywa farmę w podanym promieniu.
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

        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;

        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;

        int stems = 0;
        int pumpkins = 0;

        Set<Long> slots = new LinkedHashSet<>();

        BlockPos.MutableBlockPos pos =
                new BlockPos.MutableBlockPos();

        int centerX = center.getX();
        int centerY = center.getY();
        int centerZ = center.getZ();

        int startX = centerX - radius;
        int endX = centerX + radius;

        int startY = Math.max(
                level.getMinY(),
                centerY - verticalRadius
        );

        int endY = Math.min(
                level.getMaxY() - 1,
                centerY + verticalRadius
        );

        int startZ = centerZ - radius;
        int endZ = centerZ + radius;

        for (int x = startX; x <= endX; x++) {
            for (int z = startZ; z <= endZ; z++) {
                for (int y = startY; y <= endY; y++) {

                    pos.set(x, y, z);

                    // Nie próbujemy ładować niezaładowanych chunków.
                    if (!level.hasChunkAt(pos)) {
                        continue;
                    }

                    BlockState state = level.getBlockState(pos);

                    boolean stem = isStem(state);
                    boolean pumpkin = state.is(Blocks.PUMPKIN);

                    boolean carvedPumpkin =
                            state.is(Blocks.CARVED_PUMPKIN);

                    if (!stem && !pumpkin && !carvedPumpkin) {
                        continue;
                    }

                    if (stem) {
                        stems++;
                    }

                    if (pumpkin || carvedPumpkin) {
                        pumpkins++;
                    }

                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    minZ = Math.min(minZ, z);

                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                    maxZ = Math.max(maxZ, z);

                    // Zapisujemy miejsca zwykłych dyń.
                    if (pumpkin && slots.size() < AreaData.MAX_SLOTS) {
                        slots.add(pos.asLong());
                    }
                }
            }
        }

        // Brak znalezionych bloków farmy.
        if (stems == 0 && pumpkins == 0) {
            return null;
        }

        // Podstawowe kryteria rozpoznawania farmy.
        boolean isFarm =
                (stems >= 1 && stems + pumpkins >= 3)
                        || pumpkins >= 6;

        if (!isFarm) {
            return null;
        }

        AreaData area = new AreaData(
                minX - MARGIN,
                minY - 2,
                minZ - MARGIN,
                maxX + MARGIN,
                maxY + 2,
                maxZ + MARGIN
        );

        area.slots = slots;

        return area;
    }

    /**
     * Uzupełnia listę miejsc z dyniami w zapisanym obszarze.
     */
    public static void collectSlots(
            ClientLevel level,
            AreaData area
    ) {
        if (level == null || area == null) {
            return;
        }

        long volume =
                (long) area.sizeX()
                        * area.sizeY()
                        * area.sizeZ();

        // Ochrona przed bardzo dużym skanowaniem.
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

                    if (level.getBlockState(pos).is(Blocks.PUMPKIN)) {
                        area.addSlot(pos);
                    }
                }
            }
        }
    }
}
