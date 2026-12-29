package com.nexusindustries.x.engine.electrical;

/**
 * Thread-safe, validated energy storage buffer for NEXUS Energy (NX).
 * Every electrical machine, battery, capacitor, and generator uses this API.
 */
public class EnergyStorage {
	private long stored;
	private final long capacity;
	private final long maxInsert;
	private final long maxExtract;
	private VoltageTier voltageTier;

	public EnergyStorage(long capacity, long maxInsert, long maxExtract, VoltageTier voltageTier) {
		this.capacity = Math.max(0L, capacity);
		this.maxInsert = Math.max(0L, maxInsert);
		this.maxExtract = Math.max(0L, maxExtract);
		this.voltageTier = voltageTier == null ? VoltageTier.LV : voltageTier;
		this.stored = 0L;
	}

	public long insert(long amount, boolean simulate) {
		if (amount <= 0L) {
			return 0L;
		}
		long space = Math.max(0L, capacity - stored);
		long accepted = Math.min(space, Math.min(amount, maxInsert));
		if (!simulate && accepted > 0L) {
			stored += accepted;
		}
		return accepted;
	}

	public long extract(long amount, boolean simulate) {
		if (amount <= 0L) {
			return 0L;
		}
		long removed = Math.min(stored, Math.min(amount, maxExtract));
		if (!simulate && removed > 0L) {
			stored -= removed;
		}
		return removed;
	}

	public long stored() { return stored; }
	public long capacity() { return capacity; }
	public long maxInsert() { return maxInsert; }
	public long maxExtract() { return maxExtract; }
	public VoltageTier voltageTier() { return voltageTier; }
	public void setVoltageTier(VoltageTier tier) { this.voltageTier = tier == null ? VoltageTier.LV : tier; }

	public void setStored(long value) {
		this.stored = Math.max(0L, Math.min(capacity, value));
	}

	public double fillRatio() {
		return capacity == 0L ? 0.0 : (double) stored / (double) capacity;
	}
}
