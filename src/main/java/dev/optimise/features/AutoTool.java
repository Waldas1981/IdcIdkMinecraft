package dev.optimise.features;

import dev.optimise.config.ModConfig;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.BlockHitResult;

/**
 * Swaps to the hotbar tool that mines the block currently under the crosshair
 * the fastest. Only acts while a block is actually being broken.
 */
public final class AutoTool {

	private static boolean enabled = ModConfig.autoToolEnabled;

	private AutoTool() {
	}

	public static void toggle() {
		enabled = !enabled;
	}

	public static void onClientTick(MinecraftClient client) {
		if (!enabled || client.player == null || client.world == null || client.interactionManager == null) {
			return;
		}
		if (!(client.crosshairTarget instanceof BlockHitResult hit)) {
			return;
		}
		if (!client.interactionManager.isBreakingBlock()) {
			return;
		}

		BlockState state = client.world.getBlockState(hit.getBlockPos());
		var inventory = client.player.getInventory();

		int bestSlot = inventory.selectedSlot;
		float bestSpeed = miningSpeed(inventory.getStack(bestSlot), state);
		for (int slot = 0; slot < 9; slot++) {
			float speed = miningSpeed(inventory.getStack(slot), state);
			if (speed > bestSpeed) {
				bestSpeed = speed;
				bestSlot = slot;
			}
		}

		if (bestSlot != inventory.selectedSlot) {
			inventory.selectedSlot = bestSlot;
		}
	}

	private static float miningSpeed(ItemStack stack, BlockState state) {
		return stack.isEmpty() ? 0.0f : stack.getMiningSpeedMultiplier(state);
	}
}
