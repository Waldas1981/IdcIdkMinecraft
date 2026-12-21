package dev.optimise.esp;

import java.util.ArrayList;
import java.util.List;

import dev.optimise.config.ModConfig;
import dev.optimise.features.Farms;
import dev.optimise.features.Traps;
import dev.optimise.waypoints.Waypoints;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Entity and block outlines drawn straight onto the HUD. The world-to-screen
 * projection is done here by hand (eye position + yaw/pitch + fov), so the
 * boxes show through walls without touching the world render pipeline.
 */
public final class EspOverlay {

	private static final int COLOR_PLAYER = 0xFF44FF44;
	private static final int COLOR_HOSTILE = 0xFFFF4444;
	private static final int COLOR_PASSIVE = 0xFF44DDFF;
	private static final int COLOR_ITEM = 0xFFFFFF44;
	private static final int COLOR_CONTAINER = 0xFFFF9944;
	private static final int COLOR_WAYPOINT = 0xFFFF77FF;
	private static final int COLOR_TARGET = 0xFFFFFFFF;

	private record Box(String label, AABB box, int color, boolean rangeLimited) {
	}

	private static List<BlockPos> containers = List.of();

	private EspOverlay() {
	}

	public static void setContainers(List<BlockPos> found) {
		containers = found;
	}

	public static List<BlockPos> getContainers() {
		return containers;
	}

	public static boolean usingEsp() {
		return Minecraft.getInstance().player != null
				&& Minecraft.getInstance().level != null
				&& !Minecraft.getInstance().options.hideGui;
	}

	public static void render(GuiGraphicsExtractor graphics) {
		if (!ModConfig.hudEnabled) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			return;
		}
		LocalPlayer player = mc.player;
		List<Box> boxes = new ArrayList<>();

		boolean anyEntity = ModConfig.espPlayers || ModConfig.espHostile
				|| ModConfig.espPassive || ModConfig.espItems;
		if (anyEntity) {
			for (Entity entity : mc.level.entitiesForRendering()) {
				if (entity == player) {
					continue;
				}
				if (entity instanceof Player) {
					if (ModConfig.espPlayers) {
						boxes.add(new Box(entity.getName().getString(),
								entity.getBoundingBox(), COLOR_PLAYER, true));
					}
				} else if (entity instanceof Monster) {
					if (ModConfig.espHostile) {
						boxes.add(new Box(entity.getName().getString(),
								entity.getBoundingBox(), COLOR_HOSTILE, true));
					}
				} else if (entity instanceof Animal) {
					if (ModConfig.espPassive) {
						boxes.add(new Box(entity.getName().getString(),
								entity.getBoundingBox(), COLOR_PASSIVE, true));
					}
				} else if (entity instanceof ItemEntity) {
					if (ModConfig.espItems) {
						boxes.add(new Box(entity.getName().getString(),
								entity.getBoundingBox(), COLOR_ITEM, true));
					}
				}
			}
		}

		if (ModConfig.espContainers) {
			for (BlockPos pos : containers) {
				AABB box = new AABB(pos.getX(), pos.getY(), pos.getZ(),
						pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1);
				boxes.add(new Box("container", box, COLOR_CONTAINER, false));
			}
		}

		if (ModConfig.espWaypoints) {
			for (Waypoints.Waypoint waypoint : Waypoints.all()) {
				AABB box = new AABB(waypoint.x() - 0.4, waypoint.y() - 0.4, waypoint.z() - 0.4,
						waypoint.x() + 1.4, waypoint.y() + 1.4, waypoint.z() + 1.4);
				boxes.add(new Box(waypoint.name() + " " + (int) waypoint.distanceTo(
						player.getX(), player.getY(), player.getZ()) + "m",
						box, COLOR_WAYPOINT, false));
			}
		}

		if (ModConfig.trapEnabled && Traps.hasTrigger()) {
			AABB triggerBox = new AABB(ModConfig.trapX, ModConfig.trapY, ModConfig.trapZ,
					ModConfig.trapX + 1, ModConfig.trapY + 1, ModConfig.trapZ + 1);
			boxes.add(new Box("trigger", triggerBox, COLOR_HOSTILE, false));
		}
		if (ModConfig.trapActivate && Traps.hasLever()) {
			AABB leverBox = new AABB(ModConfig.leverX, ModConfig.leverY, ModConfig.leverZ,
					ModConfig.leverX + 1, ModConfig.leverY + 1, ModConfig.leverZ + 1);
			boxes.add(new Box("trap block", leverBox, COLOR_CONTAINER, false));
		}
		if (ModConfig.farmMonitor && Farms.hasRegion()) {
			int r = ModConfig.farmRadius;
			AABB region = new AABB(ModConfig.farmX - r, ModConfig.farmY - r,
					ModConfig.farmZ - r, ModConfig.farmX + 1 + r, ModConfig.farmY + 1 + r,
				ModConfig.farmZ + 1 + r);
			boxes.add(new Box("grinder", region, 0xFF44FFFF, false));
		}

		if (ModConfig.targetBox && mc.hitResult != null
				&& mc.hitResult.getType() == HitResult.Type.ENTITY) {
			Entity target = ((EntityHitResult) mc.hitResult).getEntity();
			boxes.add(new Box(target.getName().getString(), target.getBoundingBox(),
					COLOR_TARGET, false));
		}

		Vec3 eye = player.getEyePosition();
		double fov = mc.options.fov().get();
		for (Box entry : boxes) {
			if (entry.rangeLimited()) {
				double dx = (entry.box().minX + entry.box().maxX) / 2 - eye.x;
				double dy = (entry.box().minY + entry.box().maxY) / 2 - eye.y;
				double dz = (entry.box().minZ + entry.box().maxZ) / 2 - eye.z;
				if (dx * dx + dy * dy + dz * dz > (double) ModConfig.espRange * ModConfig.espRange) {
					continue;
				}
			}
			drawBox(graphics, mc, player, eye, fov, entry);
		}
	}

	private static void drawBox(GuiGraphicsExtractor graphics, Minecraft mc, LocalPlayer player,
			Vec3 eye, double fov, Box entry) {
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		AABB box = entry.box();
		double[] xs = { box.minX, box.maxX };
		double[] ys = { box.minY, box.maxY };
		double[] zs = { box.minZ, box.maxZ };

		int minX = Integer.MAX_VALUE;
		int minY = Integer.MAX_VALUE;
		int maxX = Integer.MIN_VALUE;
		int maxY = Integer.MIN_VALUE;
		boolean anyVisible = false;
		for (double x : xs) {
			for (double y : ys) {
				for (double z : zs) {
					int[] screen = project(player, eye, fov, width, height, x, y, z);
					if (screen == null) {
						continue;
					}
					anyVisible = true;
					minX = Math.min(minX, screen[0]);
					minY = Math.min(minY, screen[1]);
					maxX = Math.max(maxX, screen[0]);
					maxY = Math.max(maxY, screen[1]);
				}
			}
		}
		if (!anyVisible || maxX - minX < 4 || maxY - minY < 4) {
			return;
		}
		if (maxX - minX > 400) {
			return; // basically in the camera - skip the smear
		}
		int color = entry.color();
		graphics.fill(minX, minY, maxX, minY + 2, color);
		graphics.fill(minX, maxY - 2, maxX, maxY, color);
		graphics.fill(minX, minY, minX + 2, maxY, color);
		graphics.fill(maxX - 2, minY, maxX, maxY, color);

		Font font = mc.font;
		double dx = (box.minX + box.maxX) / 2 - eye.x;
		double dy = (box.minY + box.maxY) / 2 - eye.y;
		double dz = (box.minZ + box.maxZ) / 2 - eye.z;
		String label = entry.label() + " " + Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz)) + "m";
		int textWidth = font.width(label);
		int textX = Math.max(0, Math.min(width - textWidth, minX + (maxX - minX - textWidth) / 2));
		int textY = minY - 10;
		if (textY < 0) {
			textY = maxY + 3;
		}
		graphics.fill(textX - 1, textY - 1, textX + textWidth + 1, textY + 9, 0xA0000000);
		graphics.drawString(font, label, textX, textY, color, false);
	}

	/**
	 * Projects a world position onto the screen using the player's eye and
	 * rotations. Returns {x, y} or null when the point is behind the camera.
	 */
	public static int[] project(LocalPlayer player, Vec3 eye, double fov,
			int width, int height, double x, double y, double z) {
		double dx = x - eye.x;
		double dy = y - eye.y;
		double dz = z - eye.z;

		double yaw = Math.toRadians(player.getYRot());
		double pitch = Math.toRadians(player.getXRot());
		double sinYaw = Math.sin(yaw);
		double cosYaw = Math.cos(yaw);
		double sinPitch = Math.sin(pitch);
		double cosPitch = Math.cos(pitch);

		// camera basis: forward, right, up
		double fx = -sinYaw * cosPitch;
		double fy = -sinPitch;
		double fz = cosYaw * cosPitch;
		double rx = -cosYaw;
		double ry = 0.0;
		double rz = -sinYaw;
		double ux = -sinYaw * sinPitch;
		double uy = cosPitch;
		double uz = cosYaw * sinPitch;

		double depth = dx * fx + dy * fy + dz * fz;
		if (depth < 0.05) {
			return null;
		}
		double side = dx * rx + dy * ry + dz * rz;
		double up = dx * ux + dy * uy + dz * uz;

		double focal = (width / 2.0) / Math.tan(Math.toRadians(fov) / 2.0);
		int screenX = (int) Math.round(width / 2.0 + side / depth * focal);
		int screenY = (int) Math.round(height / 2.0 - up / depth * focal);
		if (screenX < -200 || screenX > width + 200 || screenY < -200 || screenY > height + 200) {
			return null;
		}
		return new int[] { screenX, screenY };
	}
}
