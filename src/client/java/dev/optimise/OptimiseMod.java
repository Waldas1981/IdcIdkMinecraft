package dev.optimise;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import dev.optimise.config.ModConfig;
import dev.optimise.esp.EspOverlay;
import dev.optimise.features.AutoBuilder;
import dev.optimise.features.Farms;
import dev.optimise.features.Traps;
import dev.optimise.features.Features;
import dev.optimise.hud.HudOverlay;
import dev.optimise.features.Auto;
import dev.optimise.features.Combat;
import dev.optimise.features.Movement;
import dev.optimise.features.Visuals;
import dev.optimise.ui.GuideScreen;
import dev.optimise.ui.OptimiseScreen;
import dev.optimise.waypoints.Waypoints;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client entry point. Registers the key bindings (the dashboard opens on the
 * physical # key), the HUD overlay and the tick loop.
 */
public class OptimiseMod implements ClientModInitializer {

	public static final String MOD_ID = "optimise";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	// Quick-access bindings. Everything else is toggled from the dashboard.
	public static KeyMapping uiKey;
	public static KeyMapping builderKey;
	public static KeyMapping espKey;
	public static KeyMapping hudKey;
	public static KeyMapping autoToolKey;
	public static KeyMapping zoomKey;
	public static KeyMapping trapKey;

	private static final Identifier HUD_ID = Identifier.fromNamespaceAndPath(MOD_ID, "overlay");

	@Override
	public void onInitializeClient() {
		ModConfig.load();
		Waypoints.load();

		KeyMapping.Category category = KeyMapping.Category.register(
				Identifier.fromNamespaceAndPath(MOD_ID, "main"));

		// On a UK layout the physical # key is the SDL backslash key (scancode 49).
		uiKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.optimise.ui", InputConstants.Type.KEYBOARD, 49, category));
		builderKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.optimise.builder", InputConstants.Type.KEYBOARD, InputConstants.KEY_B, category));
		espKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.optimise.esp", InputConstants.Type.KEYBOARD, InputConstants.KEY_H, category));
		hudKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.optimise.hud", InputConstants.Type.KEYBOARD, InputConstants.KEY_K, category));
		autoToolKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.optimise.autotool", InputConstants.Type.KEYBOARD, InputConstants.KEY_G, category));
		zoomKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.optimise.zoom", InputConstants.Type.KEYBOARD, InputConstants.KEY_Z, category));
		trapKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.optimise.trap", InputConstants.Type.KEYBOARD, InputConstants.KEY_T, category));

		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (screen instanceof OptimiseScreen optimiseScreen) {
				optimiseScreen.buildWidgets();
			} else if (screen instanceof GuideScreen guideScreen) {
				guideScreen.buildWidgets();
			}
		});

		HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, HUD_ID, (graphics, deltaTracker) -> {
			HudOverlay.render(graphics);
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (uiKey.consumeClick()) {
				client.gui.setScreen(new OptimiseScreen());
			}
			ModConfig.handleQuickKeys();
			Features.tick(client);
			Traps.tick(client);
			Farms.tick(client);
			AutoBuilder.tick(client);
			Combat.tick(client);
			Auto.tick(client);
			Movement.tick(client);
			Visuals.tick(client);
		});

		LOGGER.info("Optimise initialised - press # for the dashboard");
	}

	/** Shared helper so modules can be toggled from both keys and the dashboard. */
	public static Minecraft mc() {
		return Minecraft.getInstance();
	}
}
