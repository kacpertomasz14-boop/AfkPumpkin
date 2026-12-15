package pl.afkpumpkin;

public final class Stats {
	public long mined;
	public long carved;
	public long placed;
	public long collected;

	public void reset() {
		mined = 0;
		carved = 0;
		placed = 0;
		collected = 0;
	}
}
