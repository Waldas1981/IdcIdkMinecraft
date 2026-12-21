package dev.optimise.features;

import dev.optimise.config.ModConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Movement helpers: creative-style flight, a bigger jump and the
 * edge-protection (safe walk) trick. Flight flips the vanilla abilities
 * flags the same way creative mode does.
 */
public final class Movement {

	private static boolean flyingNow;
	private static boolean jumpBoosted;

	private Movement() {
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null) {
			return;
		}
		LocalPlayer player = mc.player;

		if (player.onGround()) {
			jumpBoosted = false;
		}

		if (ModConfig.fly) {
			var abilities = player.getAbilities();
			if (!abilities.flying) {
				abilities.mayfly = true;
				abilities.flying = true;
			}
			flyingNow = true;
		} else if (flyingNow) {
			var abilities = player.getAbilities();
			abilities.flying = false;
			abilities.mayfly = false;
			flyingNow = false;
		}

		if (ModConfig.highJump && !player.onGround() && !jumpBoosted) {
			var motion = player.getDeltaMovement();
			if (motion.y > 0.0) {
				player.setDeltaMovement(new Vec3(motion.x, motion.y * 1.5, motion.z));
				jumpBoosted = true;
			}
		}

		if (ModConfig.safeWalk && player.onGround()) {
			var motion = player.getDeltaMovement();
			int nx = player.blockPosition().getX() + (int) Math.round(motion.x);
			int nz = player.blockPosition().getZ() + (int) Math.round(motion.z);
			BlockPos ahead = new BlockPos(nx, player.blockPosition().getY(), nz);
			if (!ahead.equals(player.blockPosition())
					&& mc.level.getBlockState(ahead.below()).isAir()) {
				player.setDeltaMovement(new Vec3(0.0, motion.y, 0.0));
			}
		}
	}
}
