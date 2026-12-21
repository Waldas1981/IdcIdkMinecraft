package dev.optimise.features;

import dev.optimise.config.ModConfig;
import dev.optimise.esp.EspOverlay;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Visual extras drawn on the HUD pass: tracers, name tags, hole ESP,
 * pearl arcs, the target panel, logout markers and low-health notices.
 */
public final class Visuals {

	private static final int COLOR_PLAYER = 0xFF44FF44;
	private static final int COLOR_HOSTILE = 0xFFFF4444;
	private static final int COLOR_ANIMAL = 0xFF44DDFF;

	record Notice(String text, long until) {
	}

	private static final List<Notice> notices = new ArrayList<>();
	private static final Map<UUID, String[]> logoutByName = new LinkedHashMap<>();
	private static final Map<UUID, double[]> logoutSpots = new LinkedHashMap<>();
	private static float lastArmor = 400.0F;
	private static boolean lowHealthLatched;

	private Visuals() {
	}

	public static void notify(String text) {
		notices.add(new Notice(text, System.currentTimeMillis() + 3500L));
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null) {
			return;
		}
		LocalPlayer player = mc.player;

		if (ModConfig.logoutSpots && mc.getConnection() != null) {
			logoutByName.clear();
			for (var info : mc.getConnection().getOnlinePlayers()) {
				logoutByName.put(info.getProfile().getId(),
						new String[] { info.getProfile().getName() });
			}
			for (var entry : mc.level.players()) {
				if (entry != player) {
					logoutSpots.put(entry.getUUID(),
							new double[] { entry.getX(), entry.getY(), entry.getZ() });
				}
			}
		}

		if (!ModConfig.notifications) {
			return;
		}
		boolean lowHealth = player.getHealth() <= 6.0F;
		if (lowHealth && !lowHealthLatched) {
			notify("Low health!");
			lowHealthLatched = true;
		}
		if (!lowHealth) {
			lowHealthLatched = false;
		}

		float minArmor = 400.0F;
		var inventory = player.getInventory();
		for (int slot = 5; slot < 9; slot++) {
			var stack = inventory.getItem(slot);
			if (stack.isEmpty() || stack.getMaxDamage() <= 0) {
				continue;
			}
			minArmor = Math.min(minArmor, stack.getMaxDamage() - stack.getDamageValue());
		}
		if (minArmor < 10.0F && lastArmor >= 10.0F && minArmor < 399.0F) {
			notify("Armor is nearly broken!");
		}
		lastArmor = minArmor;
	}

	public static void render(GuiGraphicsExtractor graphics) {
		if (!EspOverlay.usingEsp() || !ModConfig.hudEnabled) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		Font font = mc.font;
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		Vec3 eye = player.getEyePosition();
		double fov = mc.options.fov().get();

		if (ModConfig.tracers) {
			drawTracers(graphics, player, eye, fov, width, height);
		}
		if (ModConfig.nametags) {
			drawNameTags(graphics, mc, font, player, eye, fov, width, height);
		}
		if (ModConfig.holeEsp) {
			drawHoles(graphics, player, eye, fov, width, height);
		}
		if (ModConfig.trajectories) {
			drawTrajectory(graphics, player, eye, fov, width, height);
		}
		if (ModConfig.targetHud) {
			drawTargetPanel(graphics, font, width);
		}
		if (ModConfig.logoutSpots) {
			drawLogoutSpots(graphics, player, eye, fov, width, height);
		}
		drawNotices(graphics, font, width);
	}

	private static void drawTracers(GuiGraphicsExtractor graphics, LocalPlayer player,
			Vec3 eye, double fov, int width, int height) {
		for (Entity entity : mc().level.entitiesForRendering()) {
			if (!relevant(player, entity)) {
				continue;
			}
			int[] screen = EspOverlay.project(player, eye, fov, width, height,
					entity.getX(), entity.getY() + entity.getBbHeight() * 0.5,
					entity.getZ());
			if (screen == null) {
				continue;
			}
			int color = bucket(entity);
			int steps = 30;
			int fromX = width / 2;
			int fromY = height - 8;
			for (int i = 0; i < steps; i++) {
				double t = i / (double) steps;
				int lx = (int) (fromX + (screen[0] - fromX) * t);
				int ly = (int) (fromY + (screen[1] - fromY) * t);
				if (i % 2 == 0) {
					graphics.fill(lx, ly, lx + 2, ly + 2, color);
				}
			}
		}
	}

	private static void drawNameTags(GuiGraphicsExtractor graphics, Minecraft mc, Font font,
			LocalPlayer player, Vec3 eye, double fov, int width, int height) {
		for (Entity entity : mc.level.entitiesForRendering()) {
			if (!(entity instanceof Player) && !(entity instanceof Monster)) {
				continue;
			}
			if (entity == player || player.distanceTo(entity) > 48.0) {
				continue;
			}
			int[] screen = EspOverlay.project(player, eye, fov, width, height, entity.getX(),
					entity.getY() + entity.getBbHeight() + 0.35, entity.getZ());
			if (screen == null) {
				continue;
			}
			String text = entity.getName().getString();
			double dist = player.distanceTo(entity);
			if (entity instanceof Player) {
				int ping = 0;
				var connection = mc.getConnection();
				if (connection != null) {
					for (var info : connection.getOnlinePlayers()) {
						if (info.getProfile().getId().equals(entity.getUUID())) {
							ping = info.getLatency();
							break;
						}
					}
				}
				text += " | " + String.format(Locale.ROOT, "%.1f", ((net.minecraft.world.entity.LivingEntity) entity).getHealth())
						+ " HP | " + ping + "ms | " + (int) dist + "m";
			} else {
				text += " | " + String.format(Locale.ROOT, "%.1f", ((net.minecraft.world.entity.LivingEntity) entity).getHealth())
						+ " HP | " + (int) dist + "m";
			}
			int tw = font.width(text);
			int tx = screen[0] - tw / 2;
			int ty = screen[1];
			graphics.fill(tx - 2, ty - 1, tx + tw + 2, ty + 10, 0xA0000000);
			graphics.drawString(font, text, tx, ty, 0xFFFFFFFF, false);
		}
	}

	private static void drawHoles(GuiGraphicsExtractor graphics, LocalPlayer player,
			Vec3 eye, double fov, int width, int height) {
		BlockPos origin = player.blockPosition();
		for (int x = -6; x <= 6; x++) {
			for (int y = -3; y <= 3; y++) {
				for (int z = -6; z <= 6; z++) {
					BlockPos pos = origin.offset(x, y, z);
					if (!isHole(player, pos)) {
						continue;
					}
					BlockState floor = mc().level.getBlockState(pos.below());
					var key = BuiltInRegistries.BLOCK.getKey(floor.getBlock());
					boolean deep = key != null && "bedrock".equals(key.getPath());
					int color = deep ? 0x5000FF55 : 0x50FFD000;
					drawOutline(graphics, player, eye, fov, width, height, pos, color);
				}
			}
		}
	}

	private static void drawTrajectory(GuiGraphicsExtractor graphics, LocalPlayer player,
			Vec3 eye, double fov, int width, int height) {
		var stack = player.getMainHandItem();
		if (stack.isEmpty() || stack.getItem() != Items.ENDER_PEARL) {
			return;
		}
		Vec3 look = player.getViewVector(1.0F);
		Vec3 position = eye;
		Vec3 velocity = look.scale(1.5);
		for (int i = 0; i < 60; i++) {
			velocity = velocity.scale(0.99).add(0.0, -0.03, 0.0);
			position = position.add(velocity);
			BlockPos block = new BlockPos((int) Math.floor(position.x),
					(int) Math.floor(position.y), (int) Math.floor(position.z));
			BlockState state = mc().level.getBlockState(block);
			if (!state.isAir() && state.getFluidState().isEmpty()) {
				marker(graphics, player, eye, fov, width, height, position, 0xFFFFD000, 2);
				return;
			}
			if (i % 2 == 0) {
				marker(graphics, player, eye, fov, width, height, position, 0xFF55FFFF, 1);
			}
		}
	}

	private static void drawTargetPanel(GuiGraphicsExtractor graphics, Font font, int width) {
		Entity target = Combat.currentTarget();
		if (target == null) {
			return;
		}
		String text = target.getName().getString() + "  "
				+ String.format(Locale.ROOT, "%.1f", ((net.minecraft.world.entity.LivingEntity) target).getHealth()) + " HP";
		int tw = font.width(text);
		int x = width / 2 - tw / 2;
		graphics.fill(x - 6, 4, x + tw + 6, 16, 0xB0000000);
		graphics.drawString(font, text, x, 6, 0xFFFFFFFF, false);
	}

	private static void drawLogoutSpots(GuiGraphicsExtractor graphics, LocalPlayer player,
			Vec3 eye, double fov, int width, int height) {
		logoutSpots.entrySet()
				.removeIf(entry -> logoutByName.containsKey(entry.getKey()));
		for (var spot : logoutSpots.values()) {
			marker(graphics, player, eye, fov, width, height,
					new Vec3(spot[0], spot[1] + 1.9, spot[2]), 0xFFFF5555, 1);
		}
	}

	private static void drawNotices(GuiGraphicsExtractor graphics, Font font, int width) {
		if (notices.isEmpty()) {
			return;
		}
		long now = System.currentTimeMillis();
		notices.removeIf(notice -> notice.until() < now);
		int y = 30;
		for (Notice notice : notices) {
			String text = notice.text();
			int tw = font.width(text);
			graphics.fill(width - tw - 14, y - 2, width - 8, y + 10, 0xB0000000);
			graphics.drawString(font, text, width - tw - 11, y, 0xFFFFFFFF, false);
			y += 14;
		}
	}

	private static void marker(GuiGraphicsExtractor graphics, LocalPlayer player, Vec3 eye,
			double fov, int width, int height, Vec3 position, int color, int size) {
		int[] screen = EspOverlay.project(player, eye, fov, width, height, position.x,
				position.y, position.z);
		if (screen == null) {
			return;
		}
		graphics.fill(screen[0] - size, screen[1] - size, screen[0] + size + 1,
				screen[1] + size + 1, color);
	}

	private static void drawOutline(GuiGraphicsExtractor graphics, LocalPlayer player,
			Vec3 eye, double fov, int width, int height, BlockPos pos, int color) {
		double[][] corners = new double[8][3];
		int index = 0;
		for (int i = 0; i < 8; i++) {
			corners[index][0] = pos.getX() + ((i & 1) == 0 ? 0.0 : 1.0);
			corners[index][1] = pos.getY() + ((i & 2) == 0 ? 0.0 : 1.0);
			corners[index][2] = pos.getZ() + ((i & 4) == 0 ? 0.0 : 1.0);
			index++;
		}
		int[][] edges = { { 0, 1 }, { 2, 3 }, { 4, 5 }, { 6, 7 }, { 0, 2 }, { 1, 3 },
				{ 4, 6 }, { 5, 7 }, { 0, 4 }, { 1, 5 }, { 2, 6 }, { 3, 7 } };
		for (int[] edge : edges) {
			int[] from = EspOverlay.project(player, eye, fov, width, height,
					corners[edge[0]][0], corners[edge[0]][1], corners[edge[0]][2]);
			int[] to = EspOverlay.project(player, eye, fov, width, height,
					corners[edge[1]][0], corners[edge[1]][1], corners[edge[1]][2]);
			if (from == null || to == null) {
				continue;
			}
			double dx = to[0] - from[0];
			double dy = to[1] - from[1];
			double length = Math.sqrt(dx * dx + dy * dy);
			int steps = Math.max(1, (int) (length / 5.0));
			for (int s = 0; s < steps; s++) {
				double t = s / (double) steps;
				int lx = (int) (from[0] + dx * t);
				int ly = (int) (from[1] + dy * t);
				if (s % 2 == 0) {
					graphics.fill(lx, ly, lx + 2, ly + 2, color);
				}
			}
		}
	}

	private static boolean isHole(LocalPlayer player, BlockPos pos) {
		var level = mc().level;
		if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()) {
			return false;
		}
		if (level.getBlockState(pos.below()).isAir()) {
			return false;
		}
		return !level.getBlockState(pos.north()).isAir()
				&& !level.getBlockState(pos.south()).isAir()
				&& !level.getBlockState(pos.east()).isAir()
				&& !level.getBlockState(pos.west()).isAir();
	}

	private static boolean relevant(LocalPlayer player, Entity entity) {
		if (entity == player || !entity.isAlive()) {
			return false;
		}
		if (entity instanceof Player) {
			return ModConfig.espPlayers && player.distanceTo(entity) <= 64.0;
		}
		if (entity instanceof Monster) {
			return ModConfig.espHostile && player.distanceTo(entity) <= 64.0;
		}
		return false;
	}

	private static int bucket(Entity entity) {
		if (entity instanceof Player) {
			return COLOR_PLAYER;
		}
		if (entity instanceof Monster) {
			return COLOR_HOSTILE;
		}
		return COLOR_ANIMAL;
	}

	private static Minecraft mc() {
		return Minecraft.getInstance();
	}
}
