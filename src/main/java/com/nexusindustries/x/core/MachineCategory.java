package com.nexusindustries.x.core;

/**
 * Categories for organizing machines, recipes, Creator Engine parts, and Field Manual navigation.
 */
public enum MachineCategory {
	RESOURCES("Basic Resources", "Ores, plates, alloys, and engineering materials"),
	MECHANICAL("Mechanical Engineering", "Shafts, gears, stress transmission, and kinetic machines"),
	ELECTRICAL("Electrical Engineering", "Cables, transformers, generators, batteries, and breakers"),
	INDUSTRIAL("Industrial Machinery", "Crushing, pressing, mixing, smelting, and assembly"),
	LOGISTICS("Item & Fluid Logistics", "Conveyors, elevators, pipes, tanks, and smart storage"),
	AUTOMATION("Industrial Automation", "Filters, sorters, controllers, and production schedulers"),
	COMPUTING("Computer Engineering", "Industrial computers, logic gates, sensors, and displays"),
	ROBOTICS("Robotics & AI", "Robotic arms, mining/transport robots, drones, and AI cores"),
	ENERGY_SCIENCE("Advanced Energy & Science", "Research labs, analyzers, nuclear, and fusion systems"),
	QUANTUM("Quantum & Nanotech", "Nanofabricators, quantum processors, matter, and antimatter"),
	SPACE("Space Engineering", "Rocket parts, launch pads, orbital stations, and thrusters"),
	GALACTIC("Galactic Civilization", "Dyson collectors, warp gates, shields, and interstellar links");

	private final String title;
	private final String description;

	MachineCategory(String title, String description) {
		this.title = title;
		this.description = description;
	}

	public String title() {
		return title;
	}

	public String description() {
		return description;
	}
}
