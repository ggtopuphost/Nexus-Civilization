package com.nexusindustries.x.engine.electrical;

/**
 * Standardized voltage tiers across the NEXUS electrical engineering system.
 */
public enum VoltageTier {
	LV(1, 32, "Low Voltage", 0xFF38BDF8),
	MV(2, 128, "Medium Voltage", 0xFFF59E0B),
	HV(3, 512, "High Voltage", 0xFFEF4444),
	EV(4, 2048, "Extreme Voltage", 0xFFA855F7),
	IV(5, 8192, "Insane Voltage", 0xFFEC4899),
	QUANTUM(6, 32768, "Quantum Voltage", 0xFF22D3EE);

	private final int index;
	private final int nominalVoltage;
	private final String displayName;
	private final int color;

	VoltageTier(int index, int nominalVoltage, String displayName, int color) {
		this.index = index;
		this.nominalVoltage = nominalVoltage;
		this.displayName = displayName;
		this.color = color;
	}

	public int index() { return index; }
	public int nominalVoltage() { return nominalVoltage; }
	public String displayName() { return displayName; }
	public int color() { return color; }

	public boolean compatibleWith(VoltageTier supply) {
		return supply.index <= this.index;
	}

	public static VoltageTier fromIndex(int index) {
		for (VoltageTier v : values()) {
			if (v.index == index) {
				return v;
			}
		}
		return LV;
	}
}
