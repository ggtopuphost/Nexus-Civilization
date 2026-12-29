package com.nexusindustries.x.engine.creator;

import com.google.gson.*;
import com.nexusindustries.x.core.MachineSpec;
import java.util.*;

/**
 * Strict, safe JSON export/import codec for NEXUS Creator Engine blueprints.
 * Enforces size caps, schema version checks, and machine ID whitelisting.
 * Never evaluates expressions, scripts, reflection, or executable payloads.
 */
public final class BlueprintCodec {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	public static final int MAX_JSON_BYTES = 65536;

	private BlueprintCodec() {}

	public static String toJson(CreatorBlueprint bp) {
		JsonObject root = new JsonObject();
		root.addProperty("schemaVersion", bp.schemaVersion());
		root.addProperty("name", bp.name());
		root.addProperty("author", bp.author());
		root.addProperty("description", bp.description());
		root.addProperty("createdAt", bp.createdAt());

		JsonArray comps = new JsonArray();
		for (CreatorBlueprint.ComponentNode c : bp.components()) {
			JsonObject obj = new JsonObject();
			obj.addProperty("nodeId", c.nodeId());
			obj.addProperty("machineId", c.machineId());
			obj.addProperty("gridX", c.gridX());
			obj.addProperty("gridY", c.gridY());
			obj.addProperty("rotation", c.rotation());
			if (!c.config().isEmpty()) {
				JsonObject cfg = new JsonObject();
				for (var e : c.config().entrySet()) {
					cfg.addProperty(CreatorBlueprint.sanitize(e.getKey(), 32, "k"),
						CreatorBlueprint.sanitize(e.getValue(), 64, ""));
				}
				obj.add("config", cfg);
			}
			comps.add(obj);
		}
		root.add("components", comps);

		JsonArray conns = new JsonArray();
		for (CreatorBlueprint.Connection conn : bp.connections()) {
			JsonObject obj = new JsonObject();
			obj.addProperty("from", conn.fromNodeId());
			obj.addProperty("to", conn.toNodeId());
			obj.addProperty("portType", conn.portType().name());
			conns.add(obj);
		}
		root.add("connections", conns);
		return GSON.toJson(root);
	}

	public static CreatorBlueprint fromJson(String json) {
		if (json == null || json.isBlank()) {
			throw new IllegalArgumentException("Blueprint JSON is empty.");
		}
		if (json.length() > MAX_JSON_BYTES) {
			throw new IllegalArgumentException("Blueprint JSON exceeds max safe size (" + MAX_JSON_BYTES + " chars).");
		}
		JsonElement parsed = JsonParser.parseString(json);
		if (!parsed.isJsonObject()) {
			throw new IllegalArgumentException("Blueprint JSON root must be an object.");
		}
		JsonObject root = parsed.getAsJsonObject();
		int version = root.has("schemaVersion") ? root.get("schemaVersion").getAsInt() : 0;
		if (version != CreatorBlueprint.SCHEMA_VERSION) {
			throw new IllegalArgumentException("Unsupported blueprint schemaVersion: " + version);
		}
		String name = root.has("name") ? root.get("name").getAsString() : "Imported Blueprint";
		String author = root.has("author") ? root.get("author").getAsString() : "Engineer";
		String desc = root.has("description") ? root.get("description").getAsString() : "";
		CreatorBlueprint bp = new CreatorBlueprint(name, author, desc);
		bp.setSchemaVersion(version);
		if (root.has("createdAt")) {
			bp.setCreatedAt(root.get("createdAt").getAsString());
		}

		if (root.has("components") && root.get("components").isJsonArray()) {
			JsonArray comps = root.getAsJsonArray("components");
			if (comps.size() > CreatorBlueprint.MAX_COMPONENTS) {
				throw new IllegalArgumentException("Blueprint exceeds max component count.");
			}
			for (JsonElement el : comps) {
				if (!el.isJsonObject()) continue;
				JsonObject o = el.getAsJsonObject();
				String nodeId = CreatorBlueprint.sanitize(o.get("nodeId").getAsString(), 32, "");
				String machineId = CreatorBlueprint.sanitize(o.get("machineId").getAsString(), 64, "");
				if (nodeId.isEmpty() || MachineSpec.byId(machineId) == null) {
					throw new IllegalArgumentException("Invalid component machineId: " + machineId);
				}
				int gx = o.get("gridX").getAsInt();
				int gy = o.get("gridY").getAsInt();
				int rot = o.has("rotation") ? (o.get("rotation").getAsInt() & 3) : 0;
				Map<String, String> cfg = new LinkedHashMap<>();
				if (o.has("config") && o.get("config").isJsonObject()) {
					for (var e : o.getAsJsonObject("config").entrySet()) {
						if (e.getValue().isJsonPrimitive()) {
							cfg.put(CreatorBlueprint.sanitize(e.getKey(), 32, ""),
								CreatorBlueprint.sanitize(e.getValue().getAsString(), 64, ""));
						}
					}
				}
				bp.addComponent(new CreatorBlueprint.ComponentNode(nodeId, machineId, gx, gy, rot, cfg));
			}
		}

		if (root.has("connections") && root.get("connections").isJsonArray()) {
			JsonArray conns = root.getAsJsonArray("connections");
			if (conns.size() > CreatorBlueprint.MAX_CONNECTIONS) {
				throw new IllegalArgumentException("Blueprint exceeds max connection count.");
			}
			for (JsonElement el : conns) {
				if (!el.isJsonObject()) continue;
				JsonObject o = el.getAsJsonObject();
				String from = CreatorBlueprint.sanitize(o.get("from").getAsString(), 32, "");
				String to = CreatorBlueprint.sanitize(o.get("to").getAsString(), 32, "");
				CreatorBlueprint.PortType pt = CreatorBlueprint.PortType.valueOf(
					CreatorBlueprint.sanitize(o.get("portType").getAsString(), 24, "MECHANICAL"));
				bp.addConnection(new CreatorBlueprint.Connection(from, to, pt));
			}
		}
		return bp;
	}
}
