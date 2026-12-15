package pl.afkpumpkin;

import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Wykrywa farmy dyń w określonym promieniu od gracza. */
public final class FarmDetector {
	public static final int RADIUS_XZ = 20;
	public static final int RADIUS_Y = 6;
	public static final int MARGIN = 3;

	private FarmDetector() {
	}

	public static boolean isStem(BlockState s) {
		return s.is(Blocks.PUMPKIN_STEM) || s.is(Blocks.ATTACHED_PUMPKIN_STEM);
	}

	/** Zachowana starsza wersja metody. */
	public static AreaData scan(ClientLevel level, BlockPos center) {
		return scan(level, center, RADIUS_XZ);
	}

	/** @param radius promień wykrywania w poziomie. */
	public static AreaData scan(ClientLevel level, BlockPos center, int radius) {
		radius = Math.max(1, Math.min(64, radius));
		int verticalRadius = Math.max(2, Math.min(RADIUS_Y, radius / 3));

		BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
		int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
		int stems = 0;
		int pumpkins = 0;
		Set<Long> slots = new LinkedHashSet<>();

		for (int x = center.getX() - radius; x <= center.getX() + radius; x++) {
			for (int z = center.getZ() - radius; z <= center.getZ() + radius; z++) {
				for (int y = center.getY() - verticalRadius; y <= center.getY() + verticalRadius; y++) {
					m.set(x, y, z);
					BlockState s = level.getBlockState(m);
					boolean stem = isStem(s);
					boolean pumpkin = s.is(Blocks.PUMPKIN);
					boolean carved = s.is(Blocks.CARVED_PUMPKIN);

					if (!stem && !pumpkin && !carved) {
						continue;
					}

					if (stem) {
						stems++;
					} else {
						pumpkins++;
					}

					if (pumpkin && slots.size() < AreaData.MAX_SLOTS) {
						slots.add(m.asLong());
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

		boolean isFarm = (stems >= 1 && stems + pumpkins >= 3) || pumpkins >= 6;
		if (!isFarm) {
			return null;
		}

		AreaData area = new AreaData(
				minX - MARGIN, minY - 2, minZ - MARGIN,
				maxX + MARGIN, maxY + 2, maxZ + MARGIN
		);
		area.slots = slots;
		return area;
	}

	/** Dodaje do obszaru pozycje wszystkich dyń, które w nim aktualnie stoją. */
	public static void collectSlots(ClientLevel level, AreaData area) {
		long volume = (long) area.sizeX() * area.sizeY() * area.sizeZ();
		if (volume > 200_000L) {
			return;
		}

		BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
		for (int x = area.minX; x <= area.maxX; x++) {
			for (int z = area.minZ; z <= area.maxZ; z++) {
				for (int y = area.minY; y <= area.maxY; y++) {
					m.set(x, y, z);
					if (level.getBlockState(m).is(Blocks.PUMPKIN)) {
						area.addSlot(m);
					}
				}
			}
		}
	}
}
