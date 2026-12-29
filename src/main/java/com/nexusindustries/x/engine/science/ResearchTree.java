package com.nexusindustries.x.engine.science;

import com.nexusindustries.x.core.TechTier;
import java.util.List;

/**
 * Interconnected 10-tier Research Tree unlocking NEXUS technologies and machinery.
 */
public final class ResearchTree {
	public static final List<ResearchNode> ALL = List.of(
		new ResearchNode("basic_engineering", "Basic Engineering", TechTier.TIER_1, 0, List.of(),
			"Core metallurgy, steel plates, machine casings, and foundational hand tools."),
		new ResearchNode("mechanical_industry", "Mechanical Industry", TechTier.TIER_2, 40, List.of("basic_engineering"),
			"Rotational shafts, gears, gearboxes, flywheels, presses, crushers, and mills."),
		new ResearchNode("electrical_engineering", "Electrical Engineering", TechTier.TIER_3, 80, List.of("mechanical_industry"),
			"Copper cables, generators, batteries, transformers, monitors, and circuit breakers."),
		new ResearchNode("fluid_engineering", "Fluid Engineering", TechTier.TIER_4, 120, List.of("electrical_engineering"),
			"Mechanical pumps, sealed pipes, and industrial 16,000 mB storage tanks."),
		new ResearchNode("industrial_automation", "Industrial Automation", TechTier.TIER_4, 160, List.of("electrical_engineering", "fluid_engineering"),
			"Conveyors, elevators, sorters, filters, assemblers, and smart storage terminals."),
		new ResearchNode("advanced_computing", "Advanced Computing", TechTier.TIER_5, 220, List.of("industrial_automation"),
			"Industrial computers, logic gates, sensors, routers, displays, and safe rule controllers."),
		new ResearchNode("robotics_ai", "Robotics and AI", TechTier.TIER_6, 300, List.of("advanced_computing"),
			"Robotic arms, mining/transport robots, drones, charging stations, and AI cores."),
		new ResearchNode("advanced_energy", "Advanced Energy & Science", TechTier.TIER_7, 420, List.of("robotics_ai"),
			"Research labs, analyzers, high-energy fission, fusion reactors, and cooling loops."),
		new ResearchNode("quantum_engineering", "Quantum & Nanotech", TechTier.TIER_8, 600, List.of("advanced_energy"),
			"Quantum processors, nanofabricators, matter synthesis, gravity fields, and antimatter."),
		new ResearchNode("space_engineering", "Space Engineering", TechTier.TIER_9, 850, List.of("quantum_engineering"),
			"Rockets, launch platforms, Orbital Station dimension, solar arrays, and life support."),
		new ResearchNode("galactic_engineering", "Galactic Engineering", TechTier.TIER_10, 1200, List.of("space_engineering"),
			"Dyson receivers, warp gates, planetary shields, mega-structures, and civilization spire.")
	);

	private ResearchTree() {}

	public static ResearchNode byId(String id) {
		for (ResearchNode n : ALL) {
			if (n.id().equals(id)) {
				return n;
			}
		}
		return ALL.getFirst();
	}

	public static boolean canUnlock(ResearchNode node, PlayerProgress progress) {
		if (progress.hasResearch(node.id())) {
			return false;
		}
		for (String pre : node.prerequisites()) {
			if (!progress.hasResearch(pre)) {
				return false;
			}
		}
		return progress.researchPoints() >= node.researchPointCost();
	}
}
