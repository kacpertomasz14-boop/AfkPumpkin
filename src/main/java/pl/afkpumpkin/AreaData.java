package pl.afkpumpkin;

import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

/** Zapamiętany prostopadłościan farmy + pola ("sloty"), na których rosły dynie. */
public final class AreaData {
	public static final int MAX_SLOTS = 2048;

	public int minX, minY, minZ, maxX, maxY, maxZ;
	public Set<Long> slots = new LinkedHashSet<>();

	public AreaData() {
	}

	public AreaData(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
		this.minX = minX;
		this.minY = minY;
		this.minZ = minZ;
		this.maxX = maxX;
		this.maxY = maxY;
		this.maxZ = maxZ;
	}

	private void ensure() {
		if (slots == null) {
			slots = new LinkedHashSet<>();
		}
	}

	public boolean contains(BlockPos p) {
		return p.getX() >= minX && p.getX() <= maxX
				&& p.getY() >= minY && p.getY() <= maxY
				&& p.getZ() >= minZ && p.getZ() <= maxZ;
	}

	/** Do sprawdzania pozycji przedmiotów leżących na ziemi. */
	public boolean contains(double x, double y, double z) {
		return x >= minX && x < maxX + 1
				&& z >= minZ && z < maxZ + 1
				&& y >= minY - 1 && y <= maxY + 2;
	}

	public AABB toAabb() {
		return new AABB(minX, minY - 1, minZ, maxX + 1, maxY + 2, maxZ + 1);
	}

	public boolean isNear(AreaData o, int margin) {
		return o.minX <= maxX + margin && o.maxX >= minX - margin
				&& o.minY <= maxY + margin && o.maxY >= minY - margin
				&& o.minZ <= maxZ + margin && o.maxZ >= minZ - margin;
	}

	/** Rozszerza obszar tak, by zawierał drugi. Zwraca true, jeśli coś się zmieniło. */
	public boolean include(AreaData o) {
		ensure();
		boolean changed = false;
		if (o.minX < minX) { minX = o.minX; changed = true; }
		if (o.minY < minY) { minY = o.minY; changed = true; }
		if (o.minZ < minZ) { minZ = o.minZ; changed = true; }
		if (o.maxX > maxX) { maxX = o.maxX; changed = true; }
		if (o.maxY > maxY) { maxY = o.maxY; changed = true; }
		if (o.maxZ > maxZ) { maxZ = o.maxZ; changed = true; }
		if (o.slots != null) {
			int before = slots.size();
			for (Long l : o.slots) {
				if (slots.size() >= MAX_SLOTS) {
					break;
				}
				slots.add(l);
			}
			if (slots.size() != before) {
				changed = true;
			}
		}
		return changed;
	}

	public boolean addSlot(BlockPos p) {
		ensure();
		if (slots.size() >= MAX_SLOTS) {
			return false;
		}
		return slots.add(p.asLong());
	}

	public boolean hasSlot(BlockPos p) {
		ensure();
		return slots.contains(p.asLong());
	}

	public int slotCount() {
		ensure();
		return slots.size();
	}

	public int sizeX() {
		return maxX - minX + 1;
	}

	public int sizeY() {
		return maxY - minY + 1;
	}

	public int sizeZ() {
		return maxZ - minZ + 1;
	}
}
