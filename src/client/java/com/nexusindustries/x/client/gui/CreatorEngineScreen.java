package com.nexusindustries.x.client.gui;

import com.nexusindustries.x.core.MachineSpec;
import com.nexusindustries.x.engine.creator.BlueprintCodec;
import com.nexusindustries.x.engine.creator.BlueprintEngine;
import com.nexusindustries.x.engine.creator.CreatorBlueprint;
import com.nexusindustries.x.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * NEXUS Creator Engine — Visual machine design workspace with component placement,
 * port wiring, live topology validation, deterministic simulation, and safe JSON blueprint save/load.
 */
public class CreatorEngineScreen extends Screen {
	private final Screen parent;
	private CreatorBlueprint blueprint = CreatorBlueprint.starterMechanicalCrusher();
	private BlueprintEngine.SimulationReport lastReport = BlueprintEngine.simulate(blueprint, 20);

	private String selectedPaletteId = "mechanical_shaft";
	private int paletteOffset = 0;
	private boolean wireMode = false;
	private CreatorBlueprint.PortType activePortType = CreatorBlueprint.PortType.MECHANICAL;
	private String wireStartNodeId = null;
	private int nextNodeCounter = 100;
	private String statusBanner = "Click grid to place • Toggle Wire mode to connect • Right-click node to remove";

	private int gridX0, gridY0, cellSize;

	public CreatorEngineScreen(Screen parent) {
		super(Component.literal("NEXUS Creator Engine"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		this.clearWidgets();
		int panelW = Math.min(this.width - 16, 620);
		int panelH = Math.min(this.height - 16, 360);
		int left = (this.width - panelW) / 2;
		int top = (this.height - panelH) / 2;

		// Top bar controls
		addRenderableWidget(Button.builder(Component.literal("§ePreset: Crusher"), btn -> {
			blueprint = CreatorBlueprint.starterMechanicalCrusher();
			lastReport = BlueprintEngine.simulate(blueprint, 20);
			statusBanner = "Loaded starter Mechanical Crusher blueprint.";
		}).bounds(left + 148, top + 6, 90, 18).build());

		addRenderableWidget(Button.builder(Component.literal("§bPreset: Grid"), btn -> {
			blueprint = CreatorBlueprint.starterPowerGrid();
			lastReport = BlueprintEngine.simulate(blueprint, 20);
			statusBanner = "Loaded Tier 3 Power Microgrid blueprint.";
		}).bounds(left + 242, top + 6, 76, 18).build());

		addRenderableWidget(Button.builder(Component.literal(wireMode ? "§aWire: ON" : "Wire: OFF"), btn -> {
			wireMode = !wireMode;
			wireStartNodeId = null;
			rebuildWidgets();
		}).bounds(left + 322, top + 6, 64, 18).build());

		addRenderableWidget(Button.builder(Component.literal(activePortType.label()), btn -> {
			var pts = CreatorBlueprint.PortType.values();
			activePortType = pts[(activePortType.ordinal() + 1) % pts.length];
			rebuildWidgets();
		}).bounds(left + 390, top + 6, 72, 18).build());

		addRenderableWidget(Button.builder(Component.literal("§aSimulate"), btn -> {
			lastReport = BlueprintEngine.simulate(blueprint, 40);
			statusBanner = lastReport.valid() ? "Simulation GREEN — throughput " + Math.round(lastReport.throughputScore()) + "%"
				: "Issues found: " + lastReport.issues().size();
		}).bounds(left + 466, top + 6, 64, 18).build());

		addRenderableWidget(Button.builder(Component.literal("Save"), btn -> saveBlueprint())
			.bounds(left + 534, top + 6, 40, 18).build());

		addRenderableWidget(Button.builder(Component.literal("Load"), btn -> loadBlueprint())
			.bounds(left + 576, top + 6, 36, 18).build());

		// Component palette (left column)
		int maxRows = Math.max(6, (panelH - 68) / 18);
		for (int i = 0; i < maxRows && paletteOffset + i < MachineSpec.ALL.size(); i++) {
			MachineSpec spec = MachineSpec.ALL.get(paletteOffset + i);
			String label = spec.name().length() > 17 ? spec.name().substring(0, 16) + "…" : spec.name();
			addRenderableWidget(Button.builder(Component.literal((spec.id().equals(selectedPaletteId) ? "§b" : "") + label), btn -> {
				selectedPaletteId = spec.id();
				wireMode = false;
				statusBanner = "Selected: " + spec.name();
				rebuildWidgets();
			}).bounds(left + 8, top + 34 + i * 18, 128, 17).build());
		}

		addRenderableWidget(Button.builder(Component.literal("▲"), btn -> {
			paletteOffset = Math.max(0, paletteOffset - 5);
			rebuildWidgets();
		}).bounds(left + 8, top + panelH - 24, 30, 16).build());
		addRenderableWidget(Button.builder(Component.literal("▼"), btn -> {
			paletteOffset = Math.min(Math.max(0, MachineSpec.ALL.size() - 6), paletteOffset + 5);
			rebuildWidgets();
		}).bounds(left + 42, top + panelH - 24, 30, 16).build());
		addRenderableWidget(Button.builder(Component.literal("Clear"), btn -> {
			blueprint = new CreatorBlueprint("Custom Design", "Engineer", "Player-created blueprint");
			lastReport = BlueprintEngine.simulate(blueprint, 20);
			wireStartNodeId = null;
			statusBanner = "Cleared workspace.";
		}).bounds(left + 76, top + panelH - 24, 60, 16).build());

		addRenderableWidget(Button.builder(Component.literal("Back"), btn -> onClose())
			.bounds(left + panelW - 50, top + panelH - 24, 42, 16).build());

		// Grid geometry
		int availW = panelW - 156;
		int availH = panelH - 122;
		cellSize = Math.max(22, Math.min(availW / CreatorBlueprint.GRID_WIDTH, availH / CreatorBlueprint.GRID_HEIGHT));
		gridX0 = left + 148;
		gridY0 = top + 34;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
		double mx = event.x();
		double my = event.y();
		int gw = CreatorBlueprint.GRID_WIDTH * cellSize;
		int gh = CreatorBlueprint.GRID_HEIGHT * cellSize;
		if (mx >= gridX0 && mx < gridX0 + gw && my >= gridY0 && my < gridY0 + gh) {
			int gx = (int) ((mx - gridX0) / cellSize);
			int gy = (int) ((my - gridY0) / cellSize);
			CreatorBlueprint.ComponentNode existing = findNodeAt(gx, gy);
			if (event.button() == 1 && existing != null) {
				blueprint.removeComponent(existing.nodeId());
				lastReport = BlueprintEngine.simulate(blueprint, 20);
				statusBanner = "Removed component.";
				return true;
			}
			if (wireMode) {
				if (existing == null) {
					wireStartNodeId = null;
					statusBanner = "Click a placed node to start wiring.";
				} else if (wireStartNodeId == null) {
					wireStartNodeId = existing.nodeId();
					statusBanner = "Wiring from " + existing.machineId() + " (" + activePortType.label() + ") — pick target node.";
				} else {
					boolean ok = blueprint.addConnection(new CreatorBlueprint.Connection(wireStartNodeId, existing.nodeId(), activePortType));
					statusBanner = ok ? "Connected " + activePortType.label() + " link." : "Link ignored (duplicate/invalid).";
					wireStartNodeId = null;
					lastReport = BlueprintEngine.simulate(blueprint, 20);
				}
				return true;
			} else if (existing == null) {
				String nid = "u" + (nextNodeCounter++);
				blueprint.addComponent(new CreatorBlueprint.ComponentNode(nid, selectedPaletteId, gx, gy, 0, Map.of()));
				lastReport = BlueprintEngine.simulate(blueprint, 20);
				statusBanner = "Placed " + selectedPaletteId + " at (" + gx + "," + gy + ").";
				return true;
			}
		}
		return super.mouseClicked(event, isDoubleClick);
	}

	private CreatorBlueprint.ComponentNode findNodeAt(int gx, int gy) {
		for (var c : blueprint.components()) {
			if (c.gridX() == gx && c.gridY() == gy) return c;
		}
		return null;
	}

	private void saveBlueprint() {
		try {
			Path dir = Minecraft.getInstance().gameDirectory.toPath().resolve("nexus_blueprints");
			Files.createDirectories(dir);
			Path file = dir.resolve("active_blueprint.json");
			Files.writeString(file, BlueprintCodec.toJson(blueprint));
			statusBanner = "§aSaved JSON → nexus_blueprints/active_blueprint.json";
		} catch (Exception e) {
			statusBanner = "§cSave failed: " + e.getMessage();
		}
	}

	private void loadBlueprint() {
		try {
			Path file = Minecraft.getInstance().gameDirectory.toPath().resolve("nexus_blueprints/active_blueprint.json");
			if (!Files.exists(file)) {
				statusBanner = "§eNo saved blueprint found yet.";
				return;
			}
			blueprint = BlueprintCodec.fromJson(Files.readString(file));
			lastReport = BlueprintEngine.simulate(blueprint, 20);
			statusBanner = "§aLoaded safe blueprint: " + blueprint.name();
		} catch (Exception e) {
			statusBanner = "§cLoad rejected: " + e.getMessage();
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		int panelW = Math.min(this.width - 16, 620);
		int panelH = Math.min(this.height - 16, 360);
		int left = (this.width - panelW) / 2;
		int top = (this.height - panelH) / 2;

		g.fill(0, 0, this.width, this.height, 0xBB020612);
		g.fill(left, top, left + panelW, top + panelH, 0xFF0A111F);
		g.outline(left, top, panelW, panelH, 0xFFA855F7);
		g.fill(left + 1, top + 1, left + panelW - 1, top + 28, 0xFF141830);
		g.text(this.font, "§d§lNEXUS CREATOR ENGINE", left + 10, top + 10, 0xFFF8FAFC);

		// Draw 12x8 workspace grid
		int gw = CreatorBlueprint.GRID_WIDTH * cellSize;
		int gh = CreatorBlueprint.GRID_HEIGHT * cellSize;
		g.fill(gridX0, gridY0, gridX0 + gw, gridY0 + gh, 0xFF060C18);
		g.outline(gridX0, gridY0, gw, gh, 0xFF334155);
		for (int gx = 0; gx <= CreatorBlueprint.GRID_WIDTH; gx++) {
			g.verticalLine(gridX0 + gx * cellSize, gridY0, gridY0 + gh, 0x2238BDF8);
		}
		for (int gy = 0; gy <= CreatorBlueprint.GRID_HEIGHT; gy++) {
			g.horizontalLine(gridX0, gridX0 + gw, gridY0 + gy * cellSize, 0x2238BDF8);
		}

		// Connections (orthogonal lines color-coded by PortType)
		Map<String, CreatorBlueprint.ComponentNode> byId = new HashMap<>();
		for (var c : blueprint.components()) byId.put(c.nodeId(), c);
		for (var conn : blueprint.connections()) {
			var a = byId.get(conn.fromNodeId());
			var b = byId.get(conn.toNodeId());
			if (a == null || b == null) continue;
			int ax = gridX0 + a.gridX() * cellSize + cellSize / 2;
			int ay = gridY0 + a.gridY() * cellSize + cellSize / 2;
			int bx = gridX0 + b.gridX() * cellSize + cellSize / 2;
			int by = gridY0 + b.gridY() * cellSize + cellSize / 2;
			g.horizontalLine(Math.min(ax, bx), Math.max(ax, bx), ay, conn.portType().color());
			g.verticalLine(bx, Math.min(ay, by), Math.max(ay, by), conn.portType().color());
		}

		// Placed component icons
		for (var c : blueprint.components()) {
			int cx = gridX0 + c.gridX() * cellSize;
			int cy = gridY0 + c.gridY() * cellSize;
			boolean sel = c.nodeId().equals(wireStartNodeId);
			g.fill(cx + 2, cy + 2, cx + cellSize - 2, cy + cellSize - 2, sel ? 0xFF312E81 : 0xFF15253D);
			g.outline(cx + 2, cy + 2, cellSize - 4, cellSize - 4, sel ? 0xFFE879F9 : 0xFF38BDF8);
			Item item = ModItems.get(c.machineId());
			if (item != null) {
				g.item(new ItemStack(item), cx + (cellSize - 16) / 2, cy + (cellSize - 16) / 2);
			}
		}

		// Simulation report box below grid
		int ry = gridY0 + gh + 6;
		int rh = (top + panelH - 30) - ry;
		g.fill(gridX0, ry, gridX0 + gw, ry + rh, 0xFF101B2E);
		g.outline(gridX0, ry, gw, rh, lastReport.valid() ? 0xFF10B981 : 0xFFF59E0B);
		g.text(this.font, statusBanner, gridX0 + 6, ry + 5, 0xFFF8FAFC);
		if (lastReport != null) {
			g.text(this.font, String.format("§6RPM: §f%.1f  §aSU: §f%.0f/%.0f  §bNX: §f+%d/-%d (loss %d)  §dScore: §f%.0f%%",
				lastReport.averageRpm(), lastReport.totalSuLoad(), lastReport.totalSuCapacity(),
				lastReport.totalNxGeneration(), lastReport.totalNxDemand(), lastReport.resistiveLossNx(), lastReport.throughputScore()),
				gridX0 + 6, ry + 18, 0xFFCBD5E1);
			if (!lastReport.issues().isEmpty()) {
				g.text(this.font, "§e! " + lastReport.issues().getFirst().message(), gridX0 + 6, ry + 31, 0xFFFDE68A);
			} else {
				g.text(this.font, "§a✓ Schema valid • Zero errors • Safe declarative JSON format", gridX0 + 6, ry + 31, 0xFF6EE7B7);
			}
		}

		super.extractRenderState(g, mouseX, mouseY, partialTick);
	}

	@Override
	public void onClose() {
		Minecraft.getInstance().gui.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
