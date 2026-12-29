package com.nexusindustries.x.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.nexusindustries.x.NexusIndustriesX;
import com.nexusindustries.x.block.NexusMachineBlock;
import com.nexusindustries.x.client.gui.CreatorEngineScreen;
import com.nexusindustries.x.client.gui.FieldManualScreen;
import com.nexusindustries.x.registry.NexusToolItem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Client entrypoint for NEXUS INDUSTRIES X on Minecraft 26.2.
 * Wires keybinds, tool/block callbacks, and non-invasive [NEXUS] Field Manual button
 * inside both Survival and Creative vanilla inventory screens via Fabric Screen API.
 */
public class NexusIndustriesXClient implements ClientModInitializer {
	public static KeyMapping OPEN_MANUAL_KEY;
	public static KeyMapping OPEN_CREATOR_KEY;

	@Override
	public void onInitializeClient() {
		KeyMapping.Category nexusCategory = KeyMapping.Category.register(NexusIndustriesX.id("nexus"));
		OPEN_MANUAL_KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.nexusindustries.open_manual",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_N,
			nexusCategory
		));
		OPEN_CREATOR_KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.nexusindustries.open_creator",
			InputConstants.Type.KEYSYM,
			GLFW.GLFW_KEY_K,
			nexusCategory
		));

		// Hook item & block client actions cleanly
		NexusToolItem.CLIENT_ACTION_HANDLER = action -> {
			Minecraft mc = Minecraft.getInstance();
			if (action == NexusToolItem.Action.OPEN_MANUAL) {
				mc.gui.setScreen(new FieldManualScreen(mc.gui.screen()));
			} else if (action == NexusToolItem.Action.OPEN_CREATOR) {
				mc.gui.setScreen(new CreatorEngineScreen(mc.gui.screen()));
			}
		};
		NexusMachineBlock.CLIENT_OPEN_MANUAL_FOR_MACHINE = machineId -> {
			Minecraft mc = Minecraft.getInstance();
			mc.gui.setScreen(new FieldManualScreen(mc.gui.screen(), machineId));
		};

		// Handle configurable keybinds
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null) return;
			while (OPEN_MANUAL_KEY.consumeClick()) {
				client.gui.setScreen(new FieldManualScreen(client.gui.screen()));
			}
			while (OPEN_CREATOR_KEY.consumeClick()) {
				client.gui.setScreen(new CreatorEngineScreen(client.gui.screen()));
			}
		});

		// Add visible NEXUS Field Manual button to vanilla Survival & Creative inventories
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen) {
				int btnX = (scaledWidth / 2) + 92;
				int btnY = (scaledHeight / 2) - 82;
				if (btnX + 54 > scaledWidth - 4) {
					btnX = scaledWidth - 58;
				}
				Button manualBtn = Button.builder(Component.literal("§bNEXUS"), b -> {
					client.gui.setScreen(new FieldManualScreen(screen));
				}).bounds(btnX, Math.max(4, btnY), 54, 18).build();
				Screens.getWidgets(screen).add(manualBtn);
			}
		});

		NexusIndustriesX.LOGGER.info("Initialized {} client: Field Manual (N), Creator Engine (K), Inventory button ready.",
			NexusIndustriesX.MOD_NAME);
	}
}
