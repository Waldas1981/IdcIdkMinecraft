package dev.optimise.ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import dev.optimise.config.ModConfig;
import dev.optimise.features.AutoBuilder;
import dev.optimise.features.Farms;
import dev.optimise.features.Traps;
import dev.optimise.waypoints.Waypoints;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The dashboard opened with the # key: eight categories, one button per
 * module, live state labels. Widgets are built once per screen init through
 * ScreenEvents.AFTER_INIT; switching categories only flips visibility so no
 * widget list is mutated while a click is being handled.
 */
public class OptimiseScreen extends Screen {

	private static final String[] CATEGORIES = { "RENDER", "HUD", "PLAYER", "PVP",
			"COMBAT", "AUTOFIGHT", "MOVE", "TRAPS", "FARMS", "WORLD", "BUILD", "VISUALS" };
	private static final String[] TABS = { "RND", "HUD", "PLY", "PVP", "CMB", "AUT",
			"MOV", "TRP", "FRM", "WLD", "BLD", "VIS" };
	private static final int PANEL_W = 380;
	private static final int PANEL_H = 264;
	private static final int ROW_H = 18;

	private static int category = 0;

	private final List<Button> tabs = new ArrayList<>();
	private final List<List<Button>> rows = new ArrayList<>();
	private final int[] rowCounts = new int[CATEGORIES.length];

	public OptimiseScreen() {
		super(Component.literal("Optimise"));
		for (int i = 0; i < CATEGORIES.length; i++) {
			rows.add(new ArrayList<>());
		}
	}

	/** Called from ScreenEvents.AFTER_INIT for this screen instance. */
	public void buildWidgets() {
		Screens.getWidgets(this).clear();
		tabs.clear();
		for (List<Button> list : rows) {
			list.clear();
		}
		Arrays.fill(rowCounts, 0);

		int px = panelX();
		int py = panelY();
		int pw = panelWidth();
		int ph = panelHeight();

		int tabWidth = (pw - 20 - 4 * (TABS.length - 1)) / TABS.length;
		for (int i = 0; i < TABS.length; i++) {
			final int index = i;
			Button tab = Button.builder(tabLabel(i), button -> {
				category = index;
				refreshVisibility();
			}).bounds(px + 10 + i * (tabWidth + 4), py + 28, tabWidth, 16).build();
			tabs.add(tab);
			Screens.getWidgets(this).add(tab);
		}

		buildRenderRows();
		buildHudRows();
		buildPlayerRows();
		buildPvpRows();
		buildCombatRows();
		buildAutoRows();
		buildMoveRows();
		buildTrapRows();
		buildFarmRows();
		buildWorldRows();
		buildBuilderRows();
		buildVisualRows();

		Button close = Button.builder(Component.literal("Done"), button -> onClose())
				.bounds(px + pw - 80, py + ph - 26, 70, 16).build();
		Screens.getWidgets(this).add(close);

		refreshVisibility();
	}

	private void buildRenderRows() {
		toggle(0, "Player ESP", () -> ModConfig.espPlayers, v -> ModConfig.espPlayers = v);
		toggle(0, "Hostile ESP", () -> ModConfig.espHostile, v -> ModConfig.espHostile = v);
		toggle(0, "Passive ESP", () -> ModConfig.espPassive, v -> ModConfig.espPassive = v);
		toggle(0, "Item ESP", () -> ModConfig.espItems, v -> ModConfig.espItems = v);
		toggle(0, "Container ESP", () -> ModConfig.espContainers, v -> ModConfig.espContainers = v);
		toggle(0, "Waypoints", () -> ModConfig.espWaypoints, v -> ModConfig.espWaypoints = v);
		cycle(0, "ESP range", () -> ModConfig.espRange, v -> ModConfig.espRange = v,
				new int[] { 32, 48, 64, 96 });
		cycle(0, "Container range", () -> ModConfig.containerRange,
				v -> ModConfig.containerRange = v, new int[] { 16, 24, 32, 48, 64 });
	}

	private void buildHudRows() {
		toggle(1, "Info stack (XYZ / FPS / clock)", () -> ModConfig.hudInfo,
				v -> ModConfig.hudInfo = v);
		toggle(1, "Keystrokes + CPS", () -> ModConfig.hudKeystrokes,
				v -> ModConfig.hudKeystrokes = v);
		toggle(1, "Armour + durability", () -> ModConfig.hudArmor, v -> ModConfig.hudArmor = v);
		toggle(1, "Potion effects", () -> ModConfig.hudEffects, v -> ModConfig.hudEffects = v);
		toggle(1, "Stock (totems / apples / pearls)", () -> ModConfig.hudStock,
				v -> ModConfig.hudStock = v);
		toggle(1, "Attack cooldown bar", () -> ModConfig.hudCooldown,
				v -> ModConfig.hudCooldown = v);
		toggle(1, "Low-health / armour notices", () -> ModConfig.notifications,
				v -> ModConfig.notifications = v);
		action(1, "Open technique guide", () -> Minecraft.getInstance().gui
				.setScreen(new GuideScreen()));
	}

	private void buildPlayerRows() {
		toggle(2, "Auto tool", () -> ModConfig.autoTool, v -> ModConfig.autoTool = v);
		toggle(2, "Auto sprint", () -> ModConfig.autoSprint, v -> ModConfig.autoSprint = v);
		toggle(2, "Auto eat", () -> ModConfig.autoEat, v -> ModConfig.autoEat = v);
		toggle(2, "Zoom (hold Z)", () -> ModConfig.zoomEnabled, v -> ModConfig.zoomEnabled = v);
		toggle(2, "Fullbright (gamma)", () -> ModConfig.fullbright, v -> ModConfig.fullbright = v);
		toggle(2, "Auto-totem (under 10 HP)", () -> ModConfig.autoTotem,
				v -> ModConfig.autoTotem = v);
	}

	private void buildPvpRows() {
		toggle(3, "Combo counter", () -> ModConfig.comboCounter,
				v -> ModConfig.comboCounter = v);
		toggle(3, "Reach display", () -> ModConfig.reachDisplay, v -> ModConfig.reachDisplay = v);
		toggle(3, "Target box", () -> ModConfig.targetBox, v -> ModConfig.targetBox = v);
		toggle(3, "Low-health warning", () -> ModConfig.lowHealthFlash,
				v -> ModConfig.lowHealthFlash = v);
	}

	private void buildCombatRows() {
		toggle(4, "Killaura (auto-attack in range)", () -> ModConfig.killAura,
				v -> ModConfig.killAura = v);
		toggle(4, "Triggerbot (crosshair only)", () -> ModConfig.triggerBot,
				v -> ModConfig.triggerBot = v);
		toggle(4, "Aim assist (soft rotate)", () -> ModConfig.aimAssist,
				v -> ModConfig.aimAssist = v);
		toggle(4, "Auto clicker", () -> ModConfig.autoClicker,
				v -> ModConfig.autoClicker = v);
		cycle(4, "Click speed", () -> ModConfig.clickCps, v -> ModConfig.clickCps = v,
				new int[] { 6, 8, 10, 12, 14, 16, 20 });
		toggle(4, "W-tap after hits", () -> ModConfig.wTap, v -> ModConfig.wTap = v);
		toggle(4, "Crit boost on attack", () -> ModConfig.crits, v -> ModConfig.crits = v);
	}

	private void buildAutoRows() {
		toggle(5, "Auto crystal (place + break)", () -> ModConfig.autoCrystal,
				v -> ModConfig.autoCrystal = v);
		toggle(5, "Surround (obsidian ring)", () -> ModConfig.surround,
				v -> ModConfig.surround = v);
		toggle(5, "Auto trap (box nearby player)", () -> ModConfig.autoTrap,
				v -> ModConfig.autoTrap = v);
		toggle(5, "Hole filler", () -> ModConfig.holeFiller,
				v -> ModConfig.holeFiller = v);
		toggle(5, "Auto web", () -> ModConfig.autoWeb, v -> ModConfig.autoWeb = v);
	}

	private void buildMoveRows() {
		toggle(6, "Fly (creative style)", () -> ModConfig.fly, v -> ModConfig.fly = v);
		toggle(6, "High jump", () -> ModConfig.highJump, v -> ModConfig.highJump = v);
		toggle(6, "Safe walk (edge guard)", () -> ModConfig.safeWalk,
				v -> ModConfig.safeWalk = v);
	}

	private void buildTrapRows() {
		toggle(7, "Trap armed (T)", () -> ModConfig.trapEnabled,
				v -> ModConfig.trapEnabled = v);
		cycle(7, "Trigger", () -> ModConfig.trapType, v -> ModConfig.trapType = v,
				new int[] { 0, 1, 2, 3 });
		action(7, "Set trigger from crosshair", () -> setFromCrosshair(true));
		action(7, "Set trap block from crosshair", () -> setFromCrosshair(false));
		cycle(7, "Trigger radius", () -> ModConfig.trapRadius,
				v -> ModConfig.trapRadius = v, new int[] { 1, 2, 3, 4 });
		toggle(7, "Alert (chat + actionbar)", () -> ModConfig.trapAlert,
				v -> ModConfig.trapAlert = v);
		toggle(7, "Activate trap block", () -> ModConfig.trapActivate,
				v -> ModConfig.trapActivate = v);
		toggle(7, "Throw held item (auto-face)", () -> ModConfig.trapThrow,
				v -> ModConfig.trapThrow = v);
		cycle(7, "Cooldown", () -> ModConfig.trapCooldown,
				v -> ModConfig.trapCooldown = v, new int[] { 1, 2, 3, 5, 10 });
	}

	private void buildFarmRows() {
		toggle(8, "Grinder monitor", () -> ModConfig.farmMonitor,
				v -> ModConfig.farmMonitor = v);
		action(8, "Set grinder region from crosshair", () -> {
			Minecraft mc = Minecraft.getInstance();
			if (mc.hitResult instanceof BlockHitResult blockHit) {
				ModConfig.farmX = blockHit.getBlockPos().getX();
				ModConfig.farmY = blockHit.getBlockPos().getY();
				ModConfig.farmZ = blockHit.getBlockPos().getZ();
				ModConfig.save();
			}
		});
		cycle(8, "Monitor radius", () -> ModConfig.farmRadius,
				v -> ModConfig.farmRadius = v, new int[] { 8, 16, 24, 32, 48 });
		toggle(8, "Auto bone meal", () -> ModConfig.autoBoneMeal,
				v -> ModConfig.autoBoneMeal = v);
		toggle(8, "Auto replant seeds", () -> ModConfig.autoReplant,
				v -> ModConfig.autoReplant = v);
		toggle(8, "Auto water MLG", () -> ModConfig.autoMlg, v -> ModConfig.autoMlg = v);
	}

	private void buildWorldRows() {
		toggle(9, "Looking-at block info", () -> ModConfig.worldLookingAt,
				v -> ModConfig.worldLookingAt = v);
		toggle(9, "Day counter + sunset timer", () -> ModConfig.worldDayCounter,
				v -> ModConfig.worldDayCounter = v);
		toggle(9, "Nearby mob density", () -> ModConfig.worldMobDensity,
				v -> ModConfig.worldMobDensity = v);
	}

	private void buildBuilderRows() {
		toggle(10, "Schematic builder (B)", () -> ModConfig.builder, v -> ModConfig.builder = v);
		cycle(10, "Placement delay", () -> ModConfig.builderPacing, v -> ModConfig.builderPacing = v,
				new int[] { 1, 2, 3, 5, 8 });
		action(10, "Add waypoint here", () -> {
			var player = Minecraft.getInstance().player;
			if (player != null) {
				Waypoints.add("WP" + (Waypoints.all().size() + 1), player.blockPosition());
			}
		});
		action(10, "Remove nearest waypoint", () -> {
			var player = Minecraft.getInstance().player;
			if (player != null) {
				Waypoints.removeNearest(player.getX(), player.getY(), player.getZ());
			}
		});
		action(10, "Clear all waypoints", Waypoints::clear);
		action(10, "Reload schematic file", AutoBuilder::reload);
	}

	/** true = trigger position, false = trap (lever/button/TNT) block. */
	private void buildVisualRows() {
		toggle(11, "Tracers", () -> ModConfig.tracers, v -> ModConfig.tracers = v);
		toggle(11, "Name tags (HP / ping / range)", () -> ModConfig.nametags,
				v -> ModConfig.nametags = v);
		toggle(11, "Hole ESP (1x1 holes)", () -> ModConfig.holeEsp,
				v -> ModConfig.holeEsp = v);
		toggle(11, "Pearl trajectory arc", () -> ModConfig.trajectories,
				v -> ModConfig.trajectories = v);
		toggle(11, "Target panel (name + HP)", () -> ModConfig.targetHud,
				v -> ModConfig.targetHud = v);
		toggle(11, "Logout spot markers", () -> ModConfig.logoutSpots,
				v -> ModConfig.logoutSpots = v);
	}

	private void setFromCrosshair(boolean trigger) {
		Minecraft mc = Minecraft.getInstance();
		if (!(mc.hitResult instanceof BlockHitResult blockHit)) {
			return;
		}
		var pos = blockHit.getBlockPos();
		if (trigger) {
			ModConfig.trapX = pos.getX();
			ModConfig.trapY = pos.getY();
			ModConfig.trapZ = pos.getZ();
		} else {
			ModConfig.leverX = pos.getX();
			ModConfig.leverY = pos.getY();
			ModConfig.leverZ = pos.getZ();
		}
		ModConfig.save();
	}

	private void toggle(int cat, String label, BooleanSupplier get, Consumer<Boolean> set) {
		int index = rowCounts[cat]++;
		Button button = Button.builder(Component.literal(stateLabel(label, get.getAsBoolean())), buttonClicked -> {
			set.accept(!get.getAsBoolean());
			ModConfig.save();
			buttonClicked.setMessage(Component.literal(stateLabel(label, get.getAsBoolean())));
		}).bounds(rowX(), rowY(cat, index), rowWidth(), 16).build();
		addRow(cat, button);
	}

	private void cycle(int cat, String label, IntSupplier get, IntConsumer set, int[] values) {
		int index = rowCounts[cat]++;
		String shown = label;
		if (label.equals("Trigger")) {
			shown = label + " (" + Traps.typeName() + ")";
		}
		Button button = Button.builder(Component.literal(cycleLabel(shown, get.getAsInt())), buttonClicked -> {
			int current = get.getAsInt();
			int position = 0;
			for (int i = 0; i < values.length; i++) {
				if (values[i] == current) {
					position = i;
					break;
				}
			}
			int next = values[(position + 1) % values.length];
			set.accept(next);
			ModConfig.save();
			String text = label.equals("Trigger")
					? label + " (" + Traps.typeName() + ")"
					: label;
			buttonClicked.setMessage(Component.literal(cycleLabel(text, next)));
		}).bounds(rowX(), rowY(cat, index), rowWidth(), 16).build();
		addRow(cat, button);
	}

	private void action(int cat, String label, Runnable run) {
		int index = rowCounts[cat]++;
		Button button = Button.builder(Component.literal(label), buttonClicked -> run.run())
				.bounds(rowX(), rowY(cat, index), rowWidth(), 16).build();
		addRow(cat, button);
	}

	private void addRow(int cat, Button button) {
		rows.get(cat).add(button);
		Screens.getWidgets(this).add(button);
	}

	private void refreshVisibility() {
		for (int i = 0; i < tabs.size(); i++) {
			tabs.get(i).setMessage(tabLabel(i));
		}
		for (int cat = 0; cat < rows.size(); cat++) {
			boolean active = cat == category;
			for (Button button : rows.get(cat)) {
				button.visible = active;
			}
		}
	}

	private Component tabLabel(int index) {
		return Component.literal(index == category ? "[" + TABS[index] + "]" : TABS[index]);
	}

	private static String stateLabel(String label, boolean on) {
		return label + (on ? "   [ON]" : "   [off]");
	}

	private static String cycleLabel(String label, int value) {
		return label + "   [" + value + "]";
	}

	private int panelWidth() {
		return Math.min(PANEL_W, this.width - 20);
	}

	private int panelHeight() {
		return Math.min(PANEL_H, this.height - 30);
	}

	private int panelX() {
		return (this.width - panelWidth()) / 2;
	}

	private int panelY() {
		return (this.height - panelHeight()) / 2;
	}

	private int rowX() {
		return panelX() + 10;
	}

	private int rowWidth() {
		return panelWidth() - 20;
	}

	private int rowY(int cat, int index) {
		return panelY() + 52 + index * ROW_H;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
			float partialTick) {
		int px = panelX();
		int py = panelY();
		int pw = panelWidth();
		int ph = panelHeight();

		graphics.fill(px - 2, py - 2, px + pw + 2, py + ph + 2, 0x66000000);
		graphics.fill(px, py, px + pw, py + ph, 0xF0161B22);
		graphics.fill(px, py, px + pw, py + 22, 0xFF1E2733);

		Font font = Minecraft.getInstance().font;
		graphics.drawString(font, "OPTIMISE", px + 10, py + 7, 0xFFE8EEF5, true);
		String categoryLabel = CATEGORIES[category] + "  -  press # or Esc to close";
		graphics.drawString(font, categoryLabel, px + pw - 10 - font.width(categoryLabel),
				py + 7, 0xFF8FA3B8, false);

		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
	}
}
