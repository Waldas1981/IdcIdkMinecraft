package dev.optimise.features;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.optimise.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Places blocks from the schematic file one at a time, bottom layer first,
 * staying within normal interaction reach. Positions are solved relative to
 * the block under the player's feet when the build is started with B.
 *
 * Placement uses a synthetic block hit on a solid neighbour so the player does
 * not have to look at anything in particular - the server only checks reach.
 */
public final class AutoBuilder {

	private static boolean active;
	private static BlockPos anchor;
	private static final List<BlockPos> remaining = new ArrayList<>();
	private static final Set<Long> failed = new HashSet<>();
	private static final Map<Long, Integer> attempts = new HashMap<>();
	private static int cooldown;
	private static int emptyPasses;
	private static String status = "";

	// horizontal neighbour offsets: n = target + offset, face points from n into target
	private static final int[] NEIGHBOUR_X = {0, 0, -1, 1};
	private static final int[] NEIGHBOUR_Z = {-1, 1, 0, 0};
	private static final Direction[] NEIGHBOUR_FACE = {
			Direction.SOUTH, Direction.NORTH, Direction.EAST, Direction.WEST
	};

	private AutoBuilder() {
	}

	public static void toggle() {
		if (active) {
			active = false;
			status = "stopped";
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || client.world == null) {
			return;
		}
		start(client);
	}

	public static String statusLine() {
		return active ? "Builder: " + status : null;
	}

	private static void start(MinecraftClient client) {
		var player = client.player;
		anchor = new BlockPos(
				(int) Math.floor(player.getX()),
				(int) Math.floor(player.getY()) - 1,
				(int) Math.floor(player.getZ()));

		remaining.clear();
		failed.clear();
		attempts.clear();
		cooldown = 0;
		emptyPasses = 0;

		for (int[] rel : Schematic.load()) {
			remaining.add(new BlockPos(
					anchor.getX() + rel[0],
					anchor.getY() + rel[1],
					anchor.getZ() + rel[2]));
		}

		// bottom layer first, inner blocks before outer ones
		remaining.sort(Comparator
				.comparingInt((BlockPos pos) -> pos.getY() - anchor.getY())
				.thenComparingInt(pos -> {
					int dx = pos.getX() - anchor.getX();
					int dz = pos.getZ() - anchor.getZ();
					return dx * dx + dz * dz;
				}));

		status = remaining.size() + " blocks";
		active = true;
	}

	public static void onClientTick(MinecraftClient client) {
		if (!active || client.player == null || client.world == null || client.interactionManager == null) {
			return;
		}
		if (cooldown > 0) {
			cooldown--;
			return;
		}

		// anything that is no longer air got placed (or was already there)
		remaining.removeIf(pos -> !client.world.getBlockState(pos).isAir());
		if (remaining.isEmpty()) {
			active = false;
			status = "done";
			return;
		}

		var player = client.player;
		var inventory = player.getInventory();

		int slot = inventory.selectedSlot;
		if (inventory.getStack(slot).isEmpty()) {
			slot = -1;
			for (int i = 0; i < 9; i++) {
				if (!inventory.getStack(i).isEmpty()) {
					slot = i;
					break;
				}
			}
		}
		if (slot < 0) {
			status = "no blocks in hotbar";
			cooldown = 20;
			return;
		}
		inventory.selectedSlot = slot;

		double eyeX = player.getX();
		double eyeY = player.getY() + 1.62;
		double eyeZ = player.getZ();

		BlockPos target = null;
		BlockPos neighbour = null;
		Direction face = null;

		for (BlockPos pos : remaining) {
			if (failed.contains(pos.asLong())) {
				continue;
			}
			double dx = pos.getX() + 0.5 - eyeX;
			double dy = pos.getY() + 0.5 - eyeY;
			double dz = pos.getZ() + 0.5 - eyeZ;
			if (dx * dx + dy * dy + dz * dz > 16.0) {
				continue; // further than 4 blocks from the eyes
			}

			BlockPos below = pos.up(-1);
			if (!client.world.getBlockState(below).isAir()) {
				target = pos;
				neighbour = below;
				face = Direction.UP;
				break;
			}

			// no floor under it yet - use whichever horizontal neighbour is closest
			BlockPos bestNeighbour = null;
			Direction bestFace = null;
			double bestDistance = Double.MAX_VALUE;
			for (int i = 0; i < 4; i++) {
				BlockPos candidate = new BlockPos(
						pos.getX() + NEIGHBOUR_X[i],
						pos.getY(),
						pos.getZ() + NEIGHBOUR_Z[i]);
				if (client.world.getBlockState(candidate).isAir()) {
					continue;
				}
				double cx = candidate.getX() + 0.5 - eyeX;
				double cz = candidate.getZ() + 0.5 - eyeZ;
				double distance = cx * cx + cz * cz;
				if (distance < bestDistance) {
					bestDistance = distance;
					bestNeighbour = candidate;
					bestFace = NEIGHBOUR_FACE[i];
				}
			}
			if (bestNeighbour != null) {
				target = pos;
				neighbour = bestNeighbour;
				face = bestFace;
				break;
			}
		}

		if (target == null) {
			// maybe every candidate is still out of reach or waiting on support
			if (++emptyPasses >= 10) {
				active = false;
				status = "stuck";
			} else {
				status = "waiting for reach/support";
				cooldown = 10;
			}
			return;
		}

		emptyPasses = 0;

		// point in the middle of the shared face between neighbour and target
		double hitX = target.getX() + 0.5;
		double hitY = target.getY() + 0.5;
		double hitZ = target.getZ() + 0.5;
		if (face == Direction.UP) {
			hitY = target.getY();
		} else if (face == Direction.DOWN) {
			hitY = target.getY() + 1;
		} else if (face == Direction.EAST) {
			hitX = target.getX();
		} else if (face == Direction.WEST) {
			hitX = target.getX() + 1;
		} else if (face == Direction.SOUTH) {
			hitZ = target.getZ();
		} else if (face == Direction.NORTH) {
			hitZ = target.getZ() + 1;
		}

		BlockHitResult hit = new BlockHitResult(new Vec3d(hitX, hitY, hitZ), face, neighbour, false);
		client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, hit);
		client.player.swingHand(Hand.MAIN_HAND);

		cooldown = ModConfig.builderPacing;
		status = remaining.size() + " blocks";

		int tries = attempts.merge(target.asLong(), 1, Integer::sum);
		if (tries >= 3 && client.world.getBlockState(target).isAir()) {
			// three failures in a row - give up on this one so we cannot loop forever
			failed.add(target.asLong());
			attempts.remove(target.asLong());
		}
	}
}
