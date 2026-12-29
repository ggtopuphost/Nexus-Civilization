package com.nexusindustries.x.core;

/**
 * The 10 survival progression technology tiers in NEXUS INDUSTRIES X.
 */
public enum TechTier {
	TIER_1(1, "Basic Engineering", "Core alloys, hand tools, and foundational crafting components.", 0xFF94A3B8),
	TIER_2(2, "Mechanical Industry", "Rotational shafts, gears, stress networks, and kinetic machinery.", 0xFFD97706),
	TIER_3(3, "Electrical Engineering", "Power generation, voltage tiers, cables, transformers, and batteries.", 0xFF0EA5E9),
	TIER_4(4, "Industrial Automation", "Conveyors, fluid pipes, smart storage, filtering, and scheduling.", 0xFF10B981),
	TIER_5(5, "Advanced Computing", "Digital logic gates, sensors, industrial computers, and networks.", 0xFF6366F1),
	TIER_6(6, "Robotics and AI", "Robotic arms, mining/transport robots, drones, and AI directors.", 0xFFEC4899),
	TIER_7(7, "Advanced Energy", "High-energy generators, nuclear safety, fusion reactors, and labs.", 0xFFF59E0B),
	TIER_8(8, "Quantum Engineering", "Nanotechnology, quantum processors, matter synthesis, and antimatter.", 0xFF8B5CF6),
	TIER_9(9, "Space Engineering", "Rocket assembly, launch pads, orbital station dimension, and mining.", 0xFF38BDF8),
	TIER_10(10, "Galactic Engineering", "Dyson arrays, warp gates, planetary shields, and galactic logistics.", 0xFF22D3EE);

	private final int level;
	private final String title;
	private final String description;
	private final int accentColor;

	TechTier(int level, String title, String description, int accentColor) {
		this.level = level;
		this.title = title;
		this.description = description;
		this.accentColor = accentColor;
	}

	public int level() {
		return level;
	}

	public String title() {
		return title;
	}

	public String description() {
		return description;
	}

	public int accentColor() {
		return accentColor;
	}

	public static TechTier fromLevel(int level) {
		for (TechTier tier : values()) {
			if (tier.level == level) {
				return tier;
			}
		}
		return TIER_1;
	}
}
