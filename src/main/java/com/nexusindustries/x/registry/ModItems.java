package com.nexusindustries.x.registry;

import com.nexusindustries.x.NexusIndustriesX;
import com.nexusindustries.x.core.MachineSpec;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/**
 * Registers all standalone NEXUS engineering materials, circuits, components, tools, and CreativeModeTab.
 */
public final class ModItems {
	public static final Map<String, Item> ITEMS = new LinkedHashMap<>();
	public static final List<String> STANDALONE_ITEM_IDS = List.of(
		// Metals & Plates
		"steel_ingot", "steel_plate", "iron_plate", "copper_plate", "gold_plate",
		"bronze_ingot", "titanium_ingot", "titanium_plate",
		// Dusts
		"iron_dust", "copper_dust", "gold_dust", "coal_dust", "silica_dust", "titanium_dust", "uranium_dust",
		// Components & Advanced Materials
		"copper_coil", "machine_casing", "carbon_composite", "superconductor",
		"basic_circuit", "advanced_circuit", "nano_circuit", "quantum_chip",
		"robot_chassis", "uranium_cell", "deuterium_cell", "antimatter_cell", "coolant_cell",
		// Space Resources & Parts
		"rocket_hull", "thruster_module", "lunar_regolith", "asteroid_ore", "helium3_pellet"
	);

	public static Item NEXUS_MANUAL;
	public static Item CREATOR_TABLET;
	public static Item ENGINEER_WRENCH;
	public static Item DIAGNOSTIC_SCANNER;
	public static Item FUEL_CANISTER;
	public static Item ROCKET_KIT;

	public static CreativeModeTab NEXUS_TAB;

	private ModItems() {}

	public static void registerAll() {
		for (String id : STANDALONE_ITEM_IDS) {
			registerSimple(id, 64);
		}
		NEXUS_MANUAL = registerTool("nexus_manual", NexusToolItem.Action.OPEN_MANUAL, "Open the NEXUS Field Manual", 1);
		CREATOR_TABLET = registerTool("creator_tablet", NexusToolItem.Action.OPEN_CREATOR, "Open the NEXUS Creator Engine", 1);
		ENGINEER_WRENCH = registerTool("engineer_wrench", NexusToolItem.Action.WRENCH, "Inspect, toggle, and tune NEXUS machines", 1);
		DIAGNOSTIC_SCANNER = registerTool("diagnostic_scanner", NexusToolItem.Action.SCANNER, "Read live progression and factory telemetry", 1);
		FUEL_CANISTER = registerTool("fuel_canister", NexusToolItem.Action.FUEL_CANISTER, "Refuel Launch Platforms and Generators", 16);
		ROCKET_KIT = registerTool("rocket_kit", NexusToolItem.Action.ROCKET_KIT, "Flight-ready Orbital Rocket Kit", 1);

		ResourceKey<CreativeModeTab> tabKey = ResourceKey.create(Registries.CREATIVE_MODE_TAB, NexusIndustriesX.id("nexus_tab"));
		NEXUS_TAB = Registry.register(
			BuiltInRegistries.CREATIVE_MODE_TAB,
			tabKey,
			FabricCreativeModeTab.builder()
				.title(Component.literal("NEXUS INDUSTRIES X"))
				.icon(() -> new ItemStack(NEXUS_MANUAL))
				.displayItems((params, output) -> {
					output.accept(NEXUS_MANUAL);
					output.accept(CREATOR_TABLET);
					output.accept(ENGINEER_WRENCH);
					output.accept(DIAGNOSTIC_SCANNER);
					output.accept(FUEL_CANISTER);
					output.accept(ROCKET_KIT);
					for (String id : STANDALONE_ITEM_IDS) {
						Item item = ITEMS.get(id);
						if (item != null) {
							output.accept(item);
						}
					}
					for (String blockId : ModBlocks.RESOURCE_BLOCK_IDS) {
						Item bi = ModBlocks.BLOCK_ITEMS.get(blockId);
						if (bi != null) {
							output.accept(bi);
						}
					}
					for (MachineSpec spec : MachineSpec.ALL) {
						Item bi = ModBlocks.BLOCK_ITEMS.get(spec.id());
						if (bi != null) {
							output.accept(bi);
						}
					}
				})
				.build()
		);

		NexusIndustriesX.LOGGER.info("Registered {} standalone items + {} block-items.", ITEMS.size(), ModBlocks.BLOCK_ITEMS.size());
	}

	private static Item registerSimple(String id, int stackSize) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, NexusIndustriesX.id(id));
		Item item = new Item(new Item.Properties().setId(key).stacksTo(stackSize));
		Registry.register(BuiltInRegistries.ITEM, key, item);
		ITEMS.put(id, item);
		return item;
	}

	private static Item registerTool(String id, NexusToolItem.Action action, String tooltip, int stackSize) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, NexusIndustriesX.id(id));
		Item item = new NexusToolItem(new Item.Properties().setId(key).stacksTo(stackSize), action, tooltip);
		Registry.register(BuiltInRegistries.ITEM, key, item);
		ITEMS.put(id, item);
		return item;
	}

	public static Item get(String id) {
		Item item = ITEMS.get(id);
		if (item != null) {
			return item;
		}
		return ModBlocks.BLOCK_ITEMS.get(id);
	}
}
