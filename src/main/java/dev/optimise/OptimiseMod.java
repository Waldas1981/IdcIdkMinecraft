package dev.optimise;

import dev.optimise.config.ModConfig;
import dev.optimise.features.AutoBuilder;
import dev.optimise.features.AutoTool;
import dev.optimise.features.PlayerEsp;
import dev.optimise.features.PvpHud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Optimise - small client-side utility mod for 1.20.1.
 * Everything is toggled in game with keybinds, config lives in config/optimise.properties.
 */
public class OptimiseMod implements ClientModInitializer {

	public static final String MOD_ID = "optimise";

	private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static KeyBinding espKey;
	private static KeyBinding builderKey;
	private static KeyBinding hudKey;
	private static KeyBinding toolKey;

	@Override
	public void onInitializeClient() {
		ModConfig.load();

		espKey = KeyBindingHelper.registerKeyBinding(
				new KeyBinding("key.optimise.esp", GLFW.GLFW_KEY_H, "category.optimise"));
		builderKey = KeyBindingHelper.registerKeyBinding(
				new KeyBinding("key.optimise.builder", GLFW.GLFW_KEY_B, "category.optimise"));
		hudKey = KeyBindingHelper.registerKeyBinding(
				new KeyBinding("key.optimise.hud", GLFW.GLFW_KEY_K, "category.optimise"));
		toolKey = KeyBindingHelper.registerKeyBinding(
				new KeyBinding("key.optimise.tool", GLFW.GLFW_KEY_G, "category.optimise"));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (espKey.wasPressed()) {
				PlayerEsp.toggle();
			}
			while (builderKey.wasPressed()) {
				AutoBuilder.toggle();
			}
			while (hudKey.wasPressed()) {
				PvpHud.toggle();
			}
			while (toolKey.wasPressed()) {
				AutoTool.toggle();
			}

			AutoTool.onClientTick(client);
			AutoBuilder.onClientTick(client);
			PvpHud.onClientTick(client);
		});

		HudRenderCallback.EVENT.register((drawContext, tickDelta) ->
				PvpHud.onHudRender(drawContext, tickDelta));
		WorldRenderEvents.AFTER_ENTITIES.register(context ->
				PlayerEsp.onWorldRender(context));

		LOGGER.info("Optimise loaded - H: ESP, B: builder, K: HUD, G: auto-tool");
	}
}
