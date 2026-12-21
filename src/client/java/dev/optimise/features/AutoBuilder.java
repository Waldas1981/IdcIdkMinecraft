package dev.optimise.features;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dev.optimise.OptimiseMod;
import dev.optimise.config.ModConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Walks a plain-text schematic line by line and places each block with
 * {@code gameMode.useItemOn}, no swing and a small delay between placements so
 * it never looks like a reach hack. Format of the file (config/optimise_schematic.txt):
 *
 * <pre>
 * # comments start with a hash
 * hut
 * 0 1 0 cobblestone
 * 0 2 0 oak_planks
 * </pre>
 *
 * Lines are "x y z block"; the first non-comment line is the structure name.
 */
public final class AutoBuilder {

	private static List<BlockPos> targets = new ArrayList<>();
	private static Set<String> placedKeys = new HashSet<>();
	private static Set<Long> failed = new HashSet<>();
	private static int cursor;
	private static int delay;
	private static String status = "idle";

	private static boolean builtIn;

	private AutoBuilder() {
	}

	public static String status() {
		return status;
	}

	public static int done() {
		return cursor;
	}

	public static int total() {
		return targets.size();
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null || mc.gameMode == null) {
			return;
		}
		if (!ModConfig.builder && !OptimiseMod.builderKey.isDown()) {
			return;
		}
		if (targets.isEmpty()) {
			ensureSchematic();
			reload();
			if (targets.isEmpty()) {
				status = "no schematic";
				return;
			}
		}
		if (cursor >= targets.size()) {
			status = "done " + targets.size() + "/" + targets.size();
			return;
		}
		if (delay > 0) {
			delay--;
			return;
		}
		delay = Math.max(1, ModConfig.builderPacing);

		BlockPos target = targets.get(cursor);
		String key = key(target);
		if (placedKeys.contains(key) || failed.contains(target.asLong())) {
			cursor++;
			return;
		}
		Vec3 eye = mc.player.getEyePosition();
		double cx = target.getX() + 0.5;
		double cy = target.getY() + 0.5;
		double cz = target.getZ() + 0.5;
		double distance = Math.sqrt((cx - eye.x) * (cx - eye.x)
				+ (cy - eye.y) * (cy - eye.y) + (cz - eye.z) * (cz - eye.z));
		if (distance > 4.0) {
			status = "move closer (" + (int) distance + "m)";
			return;
		}
		var state = mc.level.getBlockState(target);
		if (!state.isAir()) {
			placedKeys.add(key);
			status = "done " + cursor + "/" + targets.size();
			cursor++;
			return;
		}

		var current = mc.level.getBlockState(target);
		var face = Direction.UP;
		BlockPos neighbour = target.below();
		if (current.isAir() && mc.level.getBlockState(neighbour).isAir()) {
			// try the sides before giving up
			for (Direction direction : new Direction[] { Direction.NORTH, Direction.SOUTH,
					Direction.EAST, Direction.WEST }) {
				BlockPos side = target.relative(direction, 1);
				if (!mc.level.getBlockState(side).isAir()) {
					neighbour = side;
					face = direction;
					break;
				}
			}
		}
		if (mc.level.getBlockState(neighbour).isAir()) {
			failed.add(target.asLong());
			status = "no support at " + target.getX() + "," + target.getY() + "," + target.getZ();
			cursor++;
			return;
		}

		Vec3 hitVec = new Vec3(cx - face.getStepX() * 0.5,
				cy - face.getStepY() * 0.5,
				cz - face.getStepZ() * 0.5);
		BlockHitResult hit = new BlockHitResult(hitVec, face, neighbour, false);
		mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
		placedKeys.add(key);
		status = "building " + (cursor + 1) + "/" + targets.size();
		cursor++;
	}

	public static void reload() {
		targets = Schematic.load();
		placedKeys.clear();
		failed.clear();
		cursor = 0;
		delay = 0;
		status = targets.isEmpty() ? "no schematic" : "loaded " + targets.size() + " blocks";
	}

	private static void ensureSchematic() {
		if (builtIn) {
			return;
		}
		builtIn = true;
		Path file = Path.of("config", "optimise_schematic.txt");
		if (Files.exists(file)) {
			return;
		}
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, """
					# Optimise schematic - "x y z block" per line
					hut
					0 0 0 cobblestone
					1 0 0 cobblestone
					2 0 0 cobblestone
					0 0 1 cobblestone
					2 0 1 cobblestone
					0 0 2 cobblestone
					1 0 2 cobblestone
					2 0 2 cobblestone
					0 1 0 cobblestone
					2 1 0 cobblestone
					0 1 2 cobblestone
					2 1 2 cobblestone
					0 2 0 cobblestone
					1 2 0 cobblestone
					2 2 0 cobblestone
					0 2 1 cobblestone
					2 2 1 cobblestone
					0 2 2 cobblestone
					1 2 2 cobblestone
					2 2 2 cobblestone
					1 1 0 oak_planks
					1 1 2 oak_planks
					1 2 1 oak_slab
					1 1 1 crafting_table
					""");
		} catch (IOException e) {
			OptimiseMod.LOGGER.warn("Could not write default schematic", e);
		}
	}

	private static String key(BlockPos pos) {
		return pos.getX() + "," + pos.getY() + "," + pos.getZ();
	}
}
