package com.nexusindustries.x.client.gui;

import com.nexusindustries.x.NexusIndustriesX;
import com.nexusindustries.x.core.MachineCategory;
import com.nexusindustries.x.core.MachineSpec;
import com.nexusindustries.x.core.TechSystem;
import com.nexusindustries.x.engine.manual.ManualCatalog;
import com.nexusindustries.x.engine.science.PlayerProgress;
import com.nexusindustries.x.engine.science.ResearchNode;
import com.nexusindustries.x.engine.science.ResearchTree;
import com.nexusindustries.x.registry.ModItems;
import com.nexusindustries.x.registry.ModWorldState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/**
 * Premium, inventory-integrated NEXUS Field Manual UI for Minecraft 26.2.
 * Includes Dashboard, 21 Guidebook Sections, 88 Auto-Generated Machine Pages with live recipes,
 * Interactive Step-by-Step Tutorials, Create-inspired animated Ponder scenes, Research Tree,
 * 50 Tech Systems catalog, search, favorites, recents, and quick launch into Creator Engine.
 */
public class FieldManualScreen extends Screen {
	public enum Tab {
		DASHBOARD("Home"),
		GUIDE("Guide"),
		MACHINES("Machines"),
		TUTORIALS("Tutorials"),
		RESEARCH("Research"),
		SYSTEMS("50 Systems");

		final String label;
		Tab(String label) { this.label = label; }
	}

	private final Screen parent;
	private Tab activeTab = Tab.DASHBOARD;
	private EditBox searchBox;
	private String searchQuery = "";
	private int listOffset = 0;

	private ManualCatalog.GuideSection selectedSection = ManualCatalog.SECTIONS.getFirst();
	private MachineSpec selectedMachine = MachineSpec.ALL.getFirst();
	private ManualCatalog.Tutorial selectedTutorial = ManualCatalog.TUTORIALS.getFirst();
	private int tutorialStepIndex = 0;
	private int ponderFrameIndex = 0;
	private boolean ponderPlaying = true;
	private long openTimeMs = System.currentTimeMillis();
	private MachineCategory categoryFilter = null;

	public FieldManualScreen(Screen parent) {
		super(Component.literal("NEXUS Field Manual"));
		this.parent = parent;
	}

	public FieldManualScreen(Screen parent, String initialMachineId) {
		this(parent);
		MachineSpec found = MachineSpec.byId(initialMachineId);
		if (found != null) {
			this.activeTab = Tab.MACHINES;
			this.selectedMachine = found;
		}
	}

	private PlayerProgress progress() {
		var p = Minecraft.getInstance().player;
		return p != null ? ModWorldState.getProgress(p.getUUID()) : new PlayerProgress();
	}

	@Override
	protected void init() {
		this.clearWidgets();
		int panelW = Math.min(this.width - 20, 620);
		int panelH = Math.min(this.height - 20, 360);
		int left = (this.width - panelW) / 2;
		int top = (this.height - panelH) / 2;

		// Top navigation tabs
		int tabX = left + 10;
		for (Tab tab : Tab.values()) {
			int w = 64;
			Tab t = tab;
			Button b = Button.builder(Component.literal((tab == activeTab ? "§b" : "") + tab.label), btn -> {
				activeTab = t;
				listOffset = 0;
				ponderFrameIndex = 0;
				rebuildWidgets();
			}).bounds(tabX, top + 28, w, 18).build();
			addRenderableWidget(b);
			tabX += w + 3;
		}

		// Launch Creator Engine button
		addRenderableWidget(Button.builder(Component.literal("§dCreator"), btn -> {
			Minecraft.getInstance().gui.setScreen(new CreatorEngineScreen(this));
		}).bounds(left + panelW - 118, top + 6, 62, 18).build());

		// Close button
		addRenderableWidget(Button.builder(Component.literal("✕"), btn -> onClose())
			.bounds(left + panelW - 26, top + 6, 20, 18).build());

		// Search bar
		searchBox = new EditBox(this.font, left + 10, top + 52, 165, 16, Component.literal("Search..."));
		searchBox.setValue(searchQuery);
		searchBox.setHint(Component.literal("Search machines, guides..."));
		searchBox.setResponder(val -> {
			this.searchQuery = val;
			this.listOffset = 0;
			// Refresh list without losing focus — dynamic draw reads searchQuery
		});
		addRenderableWidget(searchBox);

		// Scroll / list navigation buttons
		addRenderableWidget(Button.builder(Component.literal("▲"), btn -> {
			listOffset = Math.max(0, listOffset - 5);
			rebuildWidgets();
		}).bounds(left + 10, top + panelH - 24, 30, 16).build());
		addRenderableWidget(Button.builder(Component.literal("▼"), btn -> {
			listOffset += 5;
			rebuildWidgets();
		}).bounds(left + 44, top + panelH - 24, 30, 16).build());

		// Tab-specific left list selection buttons + right-side action buttons
		int listY = top + 74;
		int maxRows = Math.max(4, (panelH - 104) / 17);

		if (activeTab == Tab.DASHBOARD) {
			addRenderableWidget(Button.builder(Component.literal("§aStart First Factory Tutorial"), btn -> {
				activeTab = Tab.TUTORIALS;
				selectedTutorial = ManualCatalog.TUTORIALS.getFirst();
				tutorialStepIndex = 0;
				rebuildWidgets();
			}).bounds(left + 190, top + 148, 175, 20).build());

			addRenderableWidget(Button.builder(Component.literal("§bBrowse 88 Machines"), btn -> {
				activeTab = Tab.MACHINES;
				rebuildWidgets();
			}).bounds(left + 372, top + 148, 130, 20).build());

			addRenderableWidget(Button.builder(Component.literal("§dOpen Creator Engine"), btn -> {
				Minecraft.getInstance().gui.setScreen(new CreatorEngineScreen(this));
			}).bounds(left + 190, top + 174, 175, 20).build());
		} else if (activeTab == Tab.GUIDE) {
			List<ManualCatalog.GuideSection> secs = ManualCatalog.searchSections(searchQuery);
			for (int i = 0; i < maxRows && listOffset + i < secs.size(); i++) {
				var s = secs.get(listOffset + i);
				String label = s.order() + ". " + trim(s.title(), 20);
				addRenderableWidget(Button.builder(Component.literal((s == selectedSection ? "§b" : "") + label), btn -> {
					selectedSection = s;
					progress().recordPageView("guide:" + s.id());
					ponderFrameIndex = 0;
					rebuildWidgets();
				}).bounds(left + 10, listY + i * 17, 165, 16).build());
			}
			addRenderableWidget(Button.builder(Component.literal(ponderPlaying ? "Pause Ponder" : "Play Ponder"), btn -> {
				ponderPlaying = !ponderPlaying;
				rebuildWidgets();
			}).bounds(left + panelW - 100, top + panelH - 24, 90, 16).build());
		} else if (activeTab == Tab.MACHINES) {
			List<MachineSpec> machines = ManualCatalog.searchMachines(searchQuery, categoryFilter);
			for (int i = 0; i < maxRows && listOffset + i < machines.size(); i++) {
				MachineSpec m = machines.get(listOffset + i);
				String label = (progress().isFavorite("machine:" + m.id()) ? "★ " : "") + trim(m.name(), 21);
				addRenderableWidget(Button.builder(Component.literal((m == selectedMachine ? "§b" : "") + label), btn -> {
					selectedMachine = m;
					progress().recordPageView("machine:" + m.id());
					ponderFrameIndex = 0;
					rebuildWidgets();
				}).bounds(left + 10, listY + i * 17, 165, 16).build());
			}
			addRenderableWidget(Button.builder(Component.literal(progress().isFavorite("machine:" + selectedMachine.id()) ? "§e★ Fav" : "☆ Fav"), btn -> {
				progress().toggleFavorite("machine:" + selectedMachine.id());
				rebuildWidgets();
			}).bounds(left + panelW - 72, top + 52, 60, 16).build());
			addRenderableWidget(Button.builder(Component.literal("Ponder Step"), btn -> {
				var frames = ManualCatalog.ponderForMachine(selectedMachine);
				ponderFrameIndex = (ponderFrameIndex + 1) % frames.size();
			}).bounds(left + panelW - 100, top + panelH - 24, 90, 16).build());
		} else if (activeTab == Tab.TUTORIALS) {
			List<ManualCatalog.Tutorial> tuts = ManualCatalog.searchTutorials(searchQuery);
			for (int i = 0; i < maxRows && listOffset + i < tuts.size(); i++) {
				var t = tuts.get(listOffset + i);
				String mark = progress().isTutorialComplete(t.id()) ? "§a✓ " : "";
				addRenderableWidget(Button.builder(Component.literal(mark + trim(t.title(), 20)), btn -> {
					selectedTutorial = t;
					tutorialStepIndex = progress().getTutorialStep(t.id());
					rebuildWidgets();
				}).bounds(left + 10, listY + i * 17, 165, 16).build());
			}
			addRenderableWidget(Button.builder(Component.literal("◀ Prev"), btn -> {
				tutorialStepIndex = Math.max(0, tutorialStepIndex - 1);
				progress().setTutorialStep(selectedTutorial.id(), tutorialStepIndex);
				rebuildWidgets();
			}).bounds(left + 190, top + panelH - 26, 62, 18).build());
			addRenderableWidget(Button.builder(Component.literal("Next ▶"), btn -> {
				if (tutorialStepIndex + 1 < selectedTutorial.steps().size()) {
					tutorialStepIndex++;
					progress().setTutorialStep(selectedTutorial.id(), tutorialStepIndex);
				} else {
					progress().completeTutorial(selectedTutorial.id());
				}
				rebuildWidgets();
			}).bounds(left + 258, top + panelH - 26, 62, 18).build());
			addRenderableWidget(Button.builder(Component.literal("§aComplete"), btn -> {
				progress().completeTutorial(selectedTutorial.id());
				rebuildWidgets();
			}).bounds(left + 326, top + panelH - 26, 70, 18).build());
			addRenderableWidget(Button.builder(Component.literal("Replay"), btn -> {
				tutorialStepIndex = 0;
				progress().setTutorialStep(selectedTutorial.id(), 0);
				rebuildWidgets();
			}).bounds(left + 402, top + panelH - 26, 56, 18).build());
		} else if (activeTab == Tab.RESEARCH) {
			for (int i = 0; i < Math.min(maxRows, ResearchTree.ALL.size()) && listOffset + i < ResearchTree.ALL.size(); i++) {
				ResearchNode node = ResearchTree.ALL.get(listOffset + i);
				boolean unlocked = progress().hasResearch(node.id());
				boolean can = ResearchTree.canUnlock(node, progress());
				String label = (unlocked ? "§a✓ " : can ? "§e! " : "§7") + trim(node.title(), 19);
				addRenderableWidget(Button.builder(Component.literal(label), btn -> {
					if (ResearchTree.canUnlock(node, progress())) {
						progress().unlockResearch(node.id(), node.researchPointCost(), node.tier());
						rebuildWidgets();
					}
				}).bounds(left + 10, listY + i * 17, 165, 16).build());
			}
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		int panelW = Math.min(this.width - 20, 620);
		int panelH = Math.min(this.height - 20, 360);
		int left = (this.width - panelW) / 2;
		int top = (this.height - panelH) / 2;

		// Soft backdrop + dark futuristic panel
		g.fill(0, 0, this.width, this.height, 0xAA020612);
		g.fill(left, top, left + panelW, top + panelH, 0xFF0C1524);
		g.outline(left, top, panelW, panelH, 0xFF38BDF8);
		g.fill(left + 1, top + 1, left + panelW - 1, top + 24, 0xFF102036);
		g.horizontalLine(left, left + panelW, top + 24, 0xFF0EA5E9);

		// Title & branding
		g.text(this.font, "§b§lNEXUS FIELD MANUAL §r§7v" + NexusIndustriesX.VERSION, left + 10, top + 9, 0xFFF8FAFC);

		// Sidebar divider
		g.verticalLine(left + 182, top + 50, top + panelH - 6, 0xFF1E3A5F);

		int rx = left + 190;
		int rw = panelW - 202;
		double elapsed = (System.currentTimeMillis() - openTimeMs) / 1000.0;

		switch (activeTab) {
			case DASHBOARD -> renderDashboard(g, rx, top + 54, rw, panelH - 64);
			case GUIDE -> renderGuide(g, rx, top + 54, rw, panelH - 84, elapsed);
			case MACHINES -> renderMachinePage(g, rx, top + 54, rw, panelH - 84, elapsed);
			case TUTORIALS -> renderTutorial(g, rx, top + 54, rw, panelH - 86, elapsed);
			case RESEARCH -> renderResearch(g, rx, top + 54, rw, panelH - 70);
			case SYSTEMS -> renderSystems(g, rx, top + 54, rw, panelH - 70);
		}

		super.extractRenderState(g, mouseX, mouseY, partialTick);
	}

	private void renderDashboard(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		PlayerProgress prog = progress();
		g.text(this.font, "§bBUILD. AUTOMATE. INNOVATE. TRANSCEND.", x, y, 0xFF38BDF8);
		g.text(this.font, "Welcome, Engineer! Everything in NEXUS INDUSTRIES X is documented here.", x, y + 14, 0xFFE2E8F0);

		// KPI cards
		int cw = (w - 16) / 3;
		drawCard(g, x, y + 32, cw, 44, "CURRENT TIER", "Tier " + prog.currentTierLevel(), prog.currentTier().title(), 0xFF38BDF8);
		drawCard(g, x + cw + 8, y + 32, cw, 44, "RESEARCH", prog.unlockedResearch().size() + "/" + ResearchTree.ALL.size(), prog.researchPoints() + " RP Available", 0xFF10B981);
		drawCard(g, x + (cw + 8) * 2, y + 32, cw, 44, "TUTORIALS", prog.completedTutorials().size() + "/" + ManualCatalog.TUTORIALS.size(), MachineSpec.ALL.size() + " Machines", 0xFFF59E0B);

		g.text(this.font, "§eRecently Viewed Pages:", x, y + 150, 0xFFFDE68A);
		int ry = y + 164;
		if (prog.recentPages().isEmpty()) {
			g.text(this.font, "§7Open any machine or guide page to track recents.", x, ry, 0xFF94A3B8);
		} else {
			for (int i = 0; i < Math.min(4, prog.recentPages().size()); i++) {
				g.text(this.font, "• " + prog.recentPages().get(i), x, ry + i * 11, 0xFFCBD5E1);
			}
		}

		g.text(this.font, "§dQuick Tip:", x, y + h - 34, 0xFFD8B4FE);
		g.textWithWordWrap(this.font, Component.literal("Reopen this manual anytime via the [NEXUS] button in your inventory or pressing [N]."), x, y + h - 22, w, 0xFF94A3B8);
	}

	private void renderGuide(GuiGraphicsExtractor g, int x, int y, int w, int h, double elapsed) {
		var s = selectedSection;
		g.text(this.font, "§b" + s.order() + ". " + s.title(), x, y, 0xFFF8FAFC);
		g.text(this.font, "§7" + s.subtitle(), x, y + 12, 0xFF94A3B8);
		g.textWithWordWrap(this.font, Component.literal(s.body()), x, y + 28, w, 0xFFE2E8F0);

		int hy = y + 96;
		for (String hl : s.highlights()) {
			g.text(this.font, "§a▸ §f" + hl, x, hy, 0xFFCBD5E1);
			hy += 11;
		}
		var frames = ManualCatalog.PONDER_SCENES.getOrDefault(s.ponderSceneId(), ManualCatalog.PONDER_SCENES.get("rotation"));
		PonderRenderer.render(g, this.font, frames.get(ponderFrameIndex % frames.size()), x, y + h - 98, w, 92, elapsed, ponderPlaying);
	}

	private void renderMachinePage(GuiGraphicsExtractor g, int x, int y, int w, int h, double elapsed) {
		MachineSpec m = selectedMachine;
		Item mItem = ModItems.get(m.id());
		if (mItem != null) {
			g.item(new ItemStack(mItem), x, y);
		}
		g.text(this.font, "§b§l" + m.name(), x + 22, y + 2, 0xFFF8FAFC);
		g.text(this.font, "§7" + m.tier().title() + " • " + m.category().title() + " • Req: " + m.requiredResearch(), x + 22, y + 13, 0xFF94A3B8);

		g.textWithWordWrap(this.font, Component.literal(m.description() + " " + m.purpose()), x, y + 28, w, 0xFFE2E8F0);

		// Stats row
		int sy = y + 60;
		g.text(this.font, "§eNX/t: §f" + m.energyPerTick() + " (" + m.voltageTier().name() + ")  §6RPM: §f" + m.rpmRequirement()
			+ "  §aSU: §f" + m.stressValue() + "  §3Fluid: §f" + m.fluidCapacityMb() + "mB", x, sy, 0xFFE2E8F0);
		g.text(this.font, "§7Slots: §f" + m.inputSlots() + " in / " + m.outputSlots() + " out  §7| Upgrade: §f" + trim(m.upgradeNote(), 42), x, sy + 12, 0xFFCBD5E1);
		g.text(this.font, "§cFix: §7" + trim(m.troubleshooting(), 62), x, sy + 24, 0xFFFCA5A5);

		// Live 3x3 Crafting Recipe Grid rendered directly from MachineSpec!
		int rx = x;
		int ry = sy + 40;
		g.text(this.font, "§aCrafting Recipe:", rx, ry, 0xFF6EE7B7);
		for (int row = 0; row < 3; row++) {
			String patRow = row < m.recipePattern().size() ? m.recipePattern().get(row) : "   ";
			for (int col = 0; col < 3; col++) {
				int sx = rx + col * 20;
				int syt = ry + 12 + row * 20;
				g.fill(sx, syt, sx + 18, syt + 18, 0xFF152236);
				g.outline(sx, syt, 18, 18, 0xFF334155);
				char ch = col < patRow.length() ? patRow.charAt(col) : ' ';
				if (ch != ' ') {
					String itemId = m.recipeKey().get(String.valueOf(ch));
					Item ing = resolveItem(itemId);
					if (ing != null) {
						g.item(new ItemStack(ing), sx + 1, syt + 1);
					}
				}
			}
		}

		// Related machines
		g.text(this.font, "§bRelated:", rx + 76, ry + 14, 0xFF38BDF8);
		for (int i = 0; i < Math.min(3, m.relatedIds().size()); i++) {
			g.text(this.font, "• " + m.relatedIds().get(i), rx + 76, ry + 26 + i * 11, 0xFFCBD5E1);
		}

		// Embedded animated Ponder scene
		var frames = ManualCatalog.ponderForMachine(m);
		PonderRenderer.render(g, this.font, frames.get(ponderFrameIndex % frames.size()), x, y + h - 84, w, 82, elapsed, ponderPlaying);
	}

	private void renderTutorial(GuiGraphicsExtractor g, int x, int y, int w, int h, double elapsed) {
		var t = selectedTutorial;
		int idx = Math.max(0, Math.min(t.steps().size() - 1, tutorialStepIndex));
		var step = t.steps().get(idx);
		boolean done = progress().isTutorialComplete(t.id());

		g.text(this.font, "§b§l" + t.title() + (done ? " §a[COMPLETED]" : ""), x, y, 0xFFF8FAFC);
		g.text(this.font, "§7Step " + (idx + 1) + "/" + t.steps().size() + " • " + t.tier().title(), x, y + 12, 0xFF94A3B8);

		g.fill(x, y + 28, x + w, y + 100, 0xFF102036);
		g.outline(x, y + 28, w, 72, 0xFF0EA5E9);
		Item req = resolveItem(step.requiredItem());
		if (req != null) {
			g.item(new ItemStack(req), x + 8, y + 36);
		}
		g.text(this.font, "§e" + step.title(), x + 30, y + 36, 0xFFFDE68A);
		g.textWithWordWrap(this.font, Component.literal(step.instruction()), x + 30, y + 50, w - 38, 0xFFE2E8F0);
		g.text(this.font, "§aTip: §f" + step.tip(), x + 10, y + 84, 0xFF6EE7B7);

		var frames = ManualCatalog.PONDER_SCENES.getOrDefault(step.ponderMode(), ManualCatalog.PONDER_SCENES.get("rotation"));
		PonderRenderer.render(g, this.font, frames.get(0), x, y + h - 98, w, 92, elapsed, ponderPlaying);
	}

	private void renderResearch(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		PlayerProgress prog = progress();
		g.text(this.font, "§b§lNEXUS Research Tree", x, y, 0xFFF8FAFC);
		g.text(this.font, "§eResearch Points: §f" + prog.researchPoints() + " RP  §7|  Unlocked: §f" + prog.unlockedResearch().size() + "/" + ResearchTree.ALL.size(), x, y + 13, 0xFFCBD5E1);
		int ry = y + 32;
		for (ResearchNode n : ResearchTree.ALL) {
			boolean u = prog.hasResearch(n.id());
			boolean c = ResearchTree.canUnlock(n, prog);
			int col = u ? 0xFF10B981 : c ? 0xFFF59E0B : 0xFF64748B;
			g.fill(x, ry, x + w, ry + 18, 0xFF101C30);
			g.outline(x, ry, w, 18, col);
			g.text(this.font, (u ? "§a[UNLOCKED] " : c ? "§e[CLICK LEFT] " : "§7[LOCKED] ") + n.tier().name() + " • " + n.title() + " (" + n.researchPointCost() + " RP)", x + 6, ry + 5, 0xFFF8FAFC);
			ry += 21;
			if (ry > y + h - 18) break;
		}
	}

	private void renderSystems(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		g.text(this.font, "§b§lThe 50 Technology Systems §7(Page " + (listOffset / 5 + 1) + ")", x, y, 0xFFF8FAFC);
		int ry = y + 18;
		int start = Math.min(TechSystem.ALL.size() - 1, listOffset);
		for (int i = start; i < TechSystem.ALL.size() && ry < y + h - 14; i++) {
			TechSystem sys = TechSystem.ALL.get(i);
			g.fill(x, ry, x + w, ry + 20, 0xFF101C30);
			g.text(this.font, "§b#" + sys.number() + " §f" + sys.name() + " §7(" + sys.tier().name() + ") §a[" + sys.depth().label() + "]", x + 4, ry + 2, 0xFFF8FAFC);
			g.text(this.font, "§7" + trim(sys.summary(), 72), x + 4, ry + 11, 0xFF94A3B8);
			ry += 23;
		}
	}

	private void drawCard(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, String big, String sub, int color) {
		g.fill(x, y, x + w, y + h, 0xFF112036);
		g.outline(x, y, w, h, color);
		g.text(this.font, label, x + 6, y + 5, color);
		g.text(this.font, big, x + 6, y + 17, 0xFFF8FAFC);
		g.text(this.font, trim(sub, 18), x + 6, y + 30, 0xFF94A3B8);
	}

	private static Item resolveItem(String fullId) {
		if (fullId == null || fullId.isBlank()) return null;
		Identifier id = Identifier.tryParse(fullId);
		if (id == null) return null;
		if (id.getNamespace().equals(NexusIndustriesX.MOD_ID)) {
			return ModItems.get(id.getPath());
		}
		return BuiltInRegistries.ITEM.getValue(id);
	}

	private static String trim(String s, int max) {
		return s.length() <= max ? s : s.substring(0, max - 1) + "…";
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
