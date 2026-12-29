package com.nexusindustries.x.engine.fluid;

/**
 * Industrial fluids supported by NEXUS pipes, pumps, tanks, reactors, and matter synthesizers.
 */
public enum NexusFluidType {
	EMPTY("empty", "Empty", 0xFF1E293B, 300),
	WATER("water", "Water", 0xFF3B82F6, 293),
	STEAM("steam", "Steam", 0xFFE2E8F0, 420),
	COOLANT("coolant", "Thermal Coolant", 0xFF06B6D4, 240),
	OIL("oil", "Crude Oil", 0xFF1F2937, 310),
	FUEL("fuel", "Refined Rocket Fuel", 0xFFF59E0B, 305),
	HYDROGEN("hydrogen", "Hydrogen Gas", 0xFF93C5FD, 210),
	DEUTERIUM("deuterium", "Deuterium Plasma Feed", 0xFF818CF8, 220),
	LIQUID_PLASMA("liquid_plasma", "Liquid Plasma", 0xFFF43F5E, 1800),
	ANTIMATTER_SLURRY("antimatter_slurry", "Contained Antimatter", 0xFFD946EF, 5000),
	QUANTUM_FLUID("quantum_fluid", "Quantum Condensate", 0xFF2DD4BF, 4);

	private final String id;
	private final String displayName;
	private final int color;
	private final int temperatureK;

	NexusFluidType(String id, String displayName, int color, int temperatureK) {
		this.id = id;
		this.displayName = displayName;
		this.color = color;
		this.temperatureK = temperatureK;
	}

	public String id() { return id; }
	public String displayName() { return displayName; }
	public int color() { return color; }
	public int temperatureK() { return temperatureK; }

	public static NexusFluidType byId(String id) {
		for (NexusFluidType t : values()) {
			if (t.id.equalsIgnoreCase(id)) {
				return t;
			}
		}
		return EMPTY;
	}
}
