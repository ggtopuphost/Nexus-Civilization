package com.nexusindustries.x.registry;

import com.nexusindustries.x.NexusIndustriesX;
import com.nexusindustries.x.core.MachineSpec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import java.util.function.Consumer;

/**
 * Interactive tool/manual item base class that executes a clean callback when used.
 * Client hooks open the Field Manual or Creator Engine without touching server classes.
 */
public class NexusToolItem extends Item {
	public enum Action {
		OPEN_MANUAL,
		OPEN_CREATOR,
		WRENCH,
		SCANNER,
		FUEL_CANISTER,
		ROCKET_KIT
	}

	private final Action action;
	private final String tooltip;
	public static Consumer<Action> CLIENT_ACTION_HANDLER = action -> {};

	public NexusToolItem(Properties properties, Action action, String tooltip) {
		super(properties);
		this.action = action;
		this.tooltip = tooltip;
	}

	public Action action() { return action; }
	public String tooltip() { return tooltip; }

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level.isClientSide() && (action == Action.OPEN_MANUAL || action == Action.OPEN_CREATOR)) {
			CLIENT_ACTION_HANDLER.accept(action);
			return InteractionResult.SUCCESS;
		}
		if (!level.isClientSide()) {
			switch (action) {
				case OPEN_MANUAL -> player.sendOverlayMessage(Component.literal("Opening NEXUS Field Manual..."));
				case OPEN_CREATOR -> player.sendOverlayMessage(Component.literal("Opening NEXUS Creator Engine..."));
				case SCANNER -> {
					var progress = ModWorldState.getProgress(player.getUUID());
					var space = ModWorldState.getSpaceState();
					player.sendSystemMessage(Component.literal("§b[NEXUS Scanner] §f" + ModWorldState.formatTierSummary(progress)
						+ " | Active Machines: " + ModWorldState.getTotalActiveMachinesAllDims()
						+ " | Mega-Structure Stage: " + space.megastructureStage() + "/" + space.MAX_STAGE));
				}
				case WRENCH -> player.sendOverlayMessage(Component.literal("§6[Wrench] §fRight-click a NEXUS machine to inspect, toggle, or configure."));
				case FUEL_CANISTER -> player.sendOverlayMessage(Component.literal("§e[Fuel Canister] §fRight-click a Launch Platform or Generator to refuel."));
				case ROCKET_KIT -> player.sendOverlayMessage(Component.literal("§b[Rocket Kit] §fInsert into a fueled Launch Platform to reach Orbit."));
			}
		}
		return InteractionResult.SUCCESS;
	}

	public static String resolveItemId(ItemStack stack) {
		if (stack == null || stack.isEmpty()) {
			return "";
		}
		var key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
		return key == null ? "" : key.toString();
	}

	public static MachineSpec specFromBlockItem(Item item) {
		var key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
		if (key == null || !key.getNamespace().equals(NexusIndustriesX.MOD_ID)) {
			return null;
		}
		return MachineSpec.byId(key.getPath());
	}
}
