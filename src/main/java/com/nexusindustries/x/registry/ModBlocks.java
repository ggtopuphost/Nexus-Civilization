package com.nexusindustries.x.registry;

import com.nexusindustries.x.NexusIndustriesX;
import com.nexusindustries.x.block.NexusMachineBlock;
import com.nexusindustries.x.blockentity.NexusMachineBlockEntity;
import com.nexusindustries.x.core.MachineSpec;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import java.util.*;

/**
 * Registers all resource/ore blocks, all 82 MachineSpec functional blocks, their BlockItems,
 * and the shared NexusMachineBlockEntity type using Minecraft 26.2 ResourceKey IDs.
 */
public final class ModBlocks {
	public static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
	public static final Map<String, Item> BLOCK_ITEMS = new LinkedHashMap<>();
	public static final List<String> RESOURCE_BLOCK_IDS = List.of(
		"titanium_ore", "deepslate_titanium_ore", "uranium_ore", "deepslate_uranium_ore", "steel_block"
	);

	public static BlockEntityType<NexusMachineBlockEntity> MACHINE_BLOCK_ENTITY_TYPE;

	private ModBlocks() {}

	public static void registerAll() {
		for (String id : RESOURCE_BLOCK_IDS) {
			ResourceKey<Block> bKey = ResourceKey.create(Registries.BLOCK, NexusIndustriesX.id(id));
			BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
				.setId(bKey)
				.strength(id.contains("deepslate") ? 4.5F : 3.2F, 6.0F)
				.sound(id.equals("steel_block") ? SoundType.METAL : SoundType.STONE);
			if (id.contains("uranium")) {
				props = props.lightLevel(s -> 4);
			}
			Block block = new Block(props);
			Registry.register(BuiltInRegistries.BLOCK, bKey, block);
			BLOCKS.put(id, block);
			registerBlockItem(id, block);
		}

		List<Block> machineBlocks = new ArrayList<>();
		for (MachineSpec spec : MachineSpec.ALL) {
			ResourceKey<Block> bKey = ResourceKey.create(Registries.BLOCK, NexusIndustriesX.id(spec.id()));
			BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
				.setId(bKey)
				.strength(2.5F, 5.0F)
				.sound(SoundType.METAL);
			if (spec.id().contains("reactor") || spec.id().contains("display") || spec.id().contains("warp")
				|| spec.id().contains("dyson") || spec.id().contains("shield") || spec.id().contains("quantum")
				|| spec.id().contains("antimatter") || spec.id().contains("civilization") || spec.id().contains("ai_core")) {
				props = props.lightLevel(s -> 8);
			}
			if (spec.id().contains("cable") || spec.id().contains("pipe") || spec.id().contains("shaft")
				|| spec.id().contains("gear") || spec.id().contains("tank")) {
				props = props.noOcclusion();
			}
			NexusMachineBlock block = new NexusMachineBlock(props, spec);
			Registry.register(BuiltInRegistries.BLOCK, bKey, block);
			BLOCKS.put(spec.id(), block);
			machineBlocks.add(block);
			registerBlockItem(spec.id(), block);
		}

		ResourceKey<BlockEntityType<?>> beKey = ResourceKey.create(Registries.BLOCK_ENTITY_TYPE, NexusIndustriesX.id("nexus_machine"));
		MACHINE_BLOCK_ENTITY_TYPE = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE,
			beKey,
			FabricBlockEntityTypeBuilder.create(
				NexusMachineBlockEntity::new,
				machineBlocks.toArray(new Block[0])
			).build()
		);

		NexusIndustriesX.LOGGER.info("Registered {} total blocks ({} functional machines).", BLOCKS.size(), machineBlocks.size());
	}

	private static void registerBlockItem(String id, Block block) {
		ResourceKey<Item> iKey = ResourceKey.create(Registries.ITEM, NexusIndustriesX.id(id));
		BlockItem bi = new BlockItem(block, new Item.Properties().setId(iKey).useBlockDescriptionPrefix());
		Registry.register(BuiltInRegistries.ITEM, iKey, bi);
		BLOCK_ITEMS.put(id, bi);
	}

	public static Block get(String id) {
		return BLOCKS.get(id);
	}
}
