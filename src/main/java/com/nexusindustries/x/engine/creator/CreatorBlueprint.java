package com.nexusindustries.x.engine.creator;

import java.time.Instant;
import java.util.*;

/**
 * Safe, structured blueprint data model for the NEXUS Creator Engine.
 * Never executes arbitrary scripts or code — stores declarative machine topology only.
 */
public class CreatorBlueprint {
	public static final int SCHEMA_VERSION = 1;
	public static final int GRID_WIDTH = 12;
	public static final int GRID_HEIGHT = 8;
	public static final int MAX_COMPONENTS = 64;
	public static final int MAX_CONNECTIONS = 128;

	public enum PortType {
		MECHANICAL("Mechanical", 0xFFF59E0B),
		ELECTRICAL("Electrical", 0xFF38BDF8),
		ITEM("Item", 0xFF10B981),
		FLUID("Fluid", 0xFF06B6D4),
		DATA("Data", 0xFFA855F7);

		private final String label;
		private final int color;

		PortType(String label, int color) {
			this.label = label;
			this.color = color;
		}

		public String label() { return label; }
		public int color() { return color; }
	}

	public record ComponentNode(
		String nodeId,
		String machineId,
		int gridX,
		int gridY,
		int rotation,
		Map<String, String> config
	) {
		public ComponentNode {
			Objects.requireNonNull(nodeId);
			Objects.requireNonNull(machineId);
			config = config == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(config));
		}
	}

	public record Connection(
		String fromNodeId,
		String toNodeId,
		PortType portType
	) {
		public Connection {
			Objects.requireNonNull(fromNodeId);
			Objects.requireNonNull(toNodeId);
			Objects.requireNonNull(portType);
		}
	}

	private int schemaVersion = SCHEMA_VERSION;
	private String name;
	private String author;
	private String description;
	private String createdAt;
	private final List<ComponentNode> components = new ArrayList<>();
	private final List<Connection> connections = new ArrayList<>();

	public CreatorBlueprint(String name, String author, String description) {
		this.name = sanitize(name, 64, "Untitled Factory");
		this.author = sanitize(author, 32, "Engineer");
		this.description = sanitize(description, 256, "Custom NEXUS Creator Engine design.");
		this.createdAt = Instant.now().toString();
	}

	public int schemaVersion() { return schemaVersion; }
	public void setSchemaVersion(int v) { this.schemaVersion = v; }
	public String name() { return name; }
	public void setName(String name) { this.name = sanitize(name, 64, "Untitled Factory"); }
	public String author() { return author; }
	public String description() { return description; }
	public void setDescription(String d) { this.description = sanitize(d, 256, ""); }
	public String createdAt() { return createdAt; }
	public void setCreatedAt(String ts) { this.createdAt = sanitize(ts, 40, Instant.now().toString()); }

	public List<ComponentNode> components() { return Collections.unmodifiableList(components); }
	public List<Connection> connections() { return Collections.unmodifiableList(connections); }

	public boolean addComponent(ComponentNode node) {
		if (components.size() >= MAX_COMPONENTS) {
			return false;
		}
		if (node.gridX() < 0 || node.gridX() >= GRID_WIDTH || node.gridY() < 0 || node.gridY() >= GRID_HEIGHT) {
			return false;
		}
		if (components.stream().anyMatch(c -> c.nodeId().equals(node.nodeId())
			|| (c.gridX() == node.gridX() && c.gridY() == node.gridY()))) {
			return false;
		}
		components.add(node);
		return true;
	}

	public void removeComponent(String nodeId) {
		components.removeIf(c -> c.nodeId().equals(nodeId));
		connections.removeIf(conn -> conn.fromNodeId().equals(nodeId) || conn.toNodeId().equals(nodeId));
	}

	public boolean addConnection(Connection conn) {
		if (connections.size() >= MAX_CONNECTIONS) {
			return false;
		}
		if (conn.fromNodeId().equals(conn.toNodeId())) {
			return false;
		}
		boolean hasFrom = components.stream().anyMatch(c -> c.nodeId().equals(conn.fromNodeId()));
		boolean hasTo = components.stream().anyMatch(c -> c.nodeId().equals(conn.toNodeId()));
		if (!hasFrom || !hasTo) {
			return false;
		}
		boolean dup = connections.stream().anyMatch(c ->
			c.fromNodeId().equals(conn.fromNodeId()) && c.toNodeId().equals(conn.toNodeId()) && c.portType() == conn.portType());
		if (dup) {
			return false;
		}
		connections.add(conn);
		return true;
	}

	public void removeConnection(String fromId, String toId, PortType type) {
		connections.removeIf(c -> c.fromNodeId().equals(fromId) && c.toNodeId().equals(toId) && c.portType() == type);
	}

	public static String sanitize(String raw, int maxLen, String fallback) {
		if (raw == null || raw.isBlank()) {
			return fallback;
		}
		String cleaned = raw.replaceAll("[\\p{Cntrl}]", "").trim();
		return cleaned.length() > maxLen ? cleaned.substring(0, maxLen) : cleaned;
	}

	/**
	 * Built-in starter blueprints demonstrating real valid factory layouts.
	 */
	public static CreatorBlueprint starterMechanicalCrusher() {
		CreatorBlueprint bp = new CreatorBlueprint("Starter Ore Crusher", "NEXUS Engineering",
			"Motor -> Shaft -> Small/Large Gear -> Industrial Crusher -> Conveyor.");
		bp.addComponent(new ComponentNode("n1", "mechanical_motor", 1, 3, 0, Map.of("role", "source")));
		bp.addComponent(new ComponentNode("n2", "mechanical_shaft", 3, 3, 0, Map.of()));
		bp.addComponent(new ComponentNode("n3", "small_gear", 5, 3, 0, Map.of()));
		bp.addComponent(new ComponentNode("n4", "large_gear", 7, 3, 0, Map.of()));
		bp.addComponent(new ComponentNode("n5", "industrial_crusher", 9, 3, 0, Map.of("role", "output")));
		bp.addComponent(new ComponentNode("n6", "mechanical_conveyor", 10, 5, 0, Map.of()));
		bp.addConnection(new Connection("n1", "n2", PortType.MECHANICAL));
		bp.addConnection(new Connection("n2", "n3", PortType.MECHANICAL));
		bp.addConnection(new Connection("n3", "n4", PortType.MECHANICAL));
		bp.addConnection(new Connection("n4", "n5", PortType.MECHANICAL));
		bp.addConnection(new Connection("n5", "n6", PortType.ITEM));
		return bp;
	}

	public static CreatorBlueprint starterPowerGrid() {
		CreatorBlueprint bp = new CreatorBlueprint("Tier 3 Power Microgrid", "NEXUS Engineering",
			"Electric Generator -> Copper Cable -> Battery -> Transformer -> Electric Motor.");
		bp.addComponent(new ComponentNode("p1", "electric_generator", 1, 3, 0, Map.of("role", "source")));
		bp.addComponent(new ComponentNode("p2", "copper_cable", 3, 3, 0, Map.of()));
		bp.addComponent(new ComponentNode("p3", "battery", 5, 2, 0, Map.of()));
		bp.addComponent(new ComponentNode("p4", "transformer", 7, 3, 0, Map.of()));
		bp.addComponent(new ComponentNode("p5", "circuit_breaker", 9, 3, 0, Map.of()));
		bp.addComponent(new ComponentNode("p6", "electric_motor", 10, 5, 0, Map.of()));
		bp.addConnection(new Connection("p1", "p2", PortType.ELECTRICAL));
		bp.addConnection(new Connection("p2", "p3", PortType.ELECTRICAL));
		bp.addConnection(new Connection("p2", "p4", PortType.ELECTRICAL));
		bp.addConnection(new Connection("p4", "p5", PortType.ELECTRICAL));
		bp.addConnection(new Connection("p5", "p6", PortType.ELECTRICAL));
		return bp;
	}
}
