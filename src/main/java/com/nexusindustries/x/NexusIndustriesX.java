package com.nexusindustries.x;

import com.nexusindustries.x.core.MachineSpec;
import com.nexusindustries.x.core.TechSystem;
import com.nexusindustries.x.engine.manual.ManualCatalog;
import com.nexusindustries.x.engine.science.PlayerProgress;
import com.nexusindustries.x.registry.ModBlocks;
import com.nexusindustries.x.registry.ModDimensions;
import com.nexusindustries.x.registry.ModItems;
import com.nexusindustries.x.registry.ModWorldState;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NexusIndustriesX implements ModInitializer {
	public static final String MOD_ID = "nexusindustries";
	public static final String MOD_NAME = "NEXUS INDUSTRIES X";
	public static final String VERSION = "1.0.0+mc26.2";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Initializing {} v{} — BUILD. AUTOMATE. INNOVATE. TRANSCEND.", MOD_NAME, VERSION);
		ModBlocks.registerAll();
		ModItems.registerAll();
		registerEvents();
		registerCommands();
		LOGGER.info("{} loaded: {} blocks, {} standalone items, {} tech systems, {} manual pages.",
			MOD_NAME, ModBlocks.BLOCKS.size(), ModItems.ITEMS.size(),
			TechSystem.ALL.size(), ManualCatalog.totalGuidePages());
	}

	private void registerEvents() {
		// First-time player onboarding: short welcome + starter Field Manual, non-repeating
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer player = handler.player;
			PlayerProgress progress = ModWorldState.getProgress(player.getUUID());
			if (!progress.isWelcomeShown()) {
				progress.setWelcomeShown(true);
				if (!player.getInventory().contains(new ItemStack(ModItems.NEXUS_MANUAL))) {
					player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.NEXUS_MANUAL));
				}
				player.sendSystemMessage(Component.literal("§b§l[NEXUS INDUSTRIES X] §r§fWelcome, Engineer! BUILD. AUTOMATE. INNOVATE. TRANSCEND."));
				player.sendSystemMessage(Component.literal("§7Open your §fNEXUS Field Manual§7 anytime: click the §b[NEXUS]§7 button in your inventory, press §eN§7, or use the manual item."));
				player.sendSystemMessage(Component.literal("§7Start the interactive §aFirst Mechanical Factory§7 tutorial inside the Field Manual."));
			}
		});

		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ModWorldState.clearAll());
	}

	private void registerCommands() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			dispatcher.register(Commands.literal("nexus")
				.then(Commands.literal("status").executes(ctx -> {
					var src = ctx.getSource();
					var space = ModWorldState.getSpaceState();
					String msg = "§b[NEXUS INDUSTRIES X v" + VERSION + "] §fMachines: " + MachineSpec.ALL.size()
						+ " | Tech Systems: " + TechSystem.ALL.size()
						+ " | Active Placed: " + ModWorldState.getTotalActiveMachinesAllDims()
						+ " | Mega-Structure: " + space.megastructureStage() + "/" + space.MAX_STAGE;
					if (src.getPlayer() != null) {
						var prog = ModWorldState.getProgress(src.getPlayer().getUUID());
						src.sendSuccess(() -> Component.literal(msg + " | " + ModWorldState.formatTierSummary(prog)), false);
					} else {
						src.sendSuccess(() -> Component.literal(msg), false);
					}
					return 1;
				}))
				.then(Commands.literal("rp").executes(ctx -> {
					ServerPlayer p = ctx.getSource().getPlayerOrException();
					PlayerProgress prog = ModWorldState.getProgress(p.getUUID());
					prog.addResearchPoints(100);
					ctx.getSource().sendSuccess(() -> Component.literal("§aAdded +100 RP. Total: " + prog.researchPoints() + " RP"), false);
					return 1;
				}))
				.then(Commands.literal("orbit").executes(ctx -> {
					ServerPlayer p = ctx.getSource().getPlayerOrException();
					if (ModDimensions.launchToOrbit(p)) {
						ctx.getSource().sendSuccess(() -> Component.literal("§bArrived at NEXUS Orbital Station."), false);
						return 1;
					}
					ctx.getSource().sendFailure(Component.literal("Orbital Station dimension unavailable."));
					return 0;
				}))
				.then(Commands.literal("return").executes(ctx -> {
					ServerPlayer p = ctx.getSource().getPlayerOrException();
					if (ModDimensions.returnToOverworld(p)) {
						ctx.getSource().sendSuccess(() -> Component.literal("§bReturned to Overworld surface."), false);
						return 1;
					}
					ctx.getSource().sendFailure(Component.literal("Overworld unavailable."));
					return 0;
				}))
			);
		});
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
