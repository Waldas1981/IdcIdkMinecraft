package dev.optimise.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import dev.optimise.OptimiseMod;

/**
 * Every module switch lives here, backed by a plain properties file in
 * config/optimise.properties. Defaults are chosen so a fresh install looks
 * useful on an SMP without turning the screen into soup.
 */
public final class ModConfig {

	// --- render / ESP ---
	public static boolean espPlayers = true;
	public static boolean espHostile = false;
	public static boolean espPassive = false;
	public static boolean espItems = false;
	public static boolean espContainers = false;
	public static boolean espWaypoints = true;
	public static boolean targetBox = true;
	public static int espRange = 48;
	public static int containerRange = 32;

	// --- HUD ---
	public static boolean hudInfo = true;
	public static boolean hudKeystrokes = true;
	public static boolean hudArmor = true;
	public static boolean hudEffects = true;
	public static boolean hudStock = true;
	public static boolean hudCooldown = true;
	public static boolean lowHealthFlash = true;

	// --- player ---
	public static boolean autoTool = true;
	public static boolean autoSprint = false;
	public static boolean autoEat = false;
	public static boolean zoomEnabled = true;
	public static boolean fullbright = false;
	public static boolean autoTotem = false;

	// --- PvP ---
	public static boolean comboCounter = true;
	public static boolean reachDisplay = true;

	// --- traps ---
	public static boolean trapEnabled = false;
	public static int trapType = 0; // 0 block, 1 plate, 2 approach, 3 hurt
	public static int trapRadius = 1;
	public static boolean trapAlert = true;
	public static boolean trapActivate = false;
	public static boolean trapThrow = false;
	public static int trapCooldown = 3;
	public static int trapX = Integer.MIN_VALUE;
	public static int trapY = Integer.MIN_VALUE;
	public static int trapZ = Integer.MIN_VALUE;
	public static int leverX = Integer.MIN_VALUE;
	public static int leverY = Integer.MIN_VALUE;
	public static int leverZ = Integer.MIN_VALUE;

	// --- farms / grinder ---
	public static boolean farmMonitor = false;
	public static int farmRadius = 16;
	public static int farmX = Integer.MIN_VALUE;
	public static int farmY = Integer.MIN_VALUE;
	public static int farmZ = Integer.MIN_VALUE;
	public static boolean autoBoneMeal = false;
	public static boolean autoReplant = false;
	public static boolean autoMlg = false;

	// --- world ---
	public static boolean worldLookingAt = false;
	public static boolean worldDayCounter = false;
	public static boolean worldMobDensity = false;

	// --- builder ---
	public static boolean builder = false;
	public static int builderPacing = 3;

	// --- HUD master switch (quick key K) ---
	public static boolean hudEnabled = true;

	private static final Path FILE = Path.of("config", "optimise.properties");

	private ModConfig() {
	}

	public static void load() {
		if (!Files.exists(FILE)) {
			save();
			return;
		}
		Properties props = new Properties();
		try {
			props.load(Files.newBufferedReader(FILE));
		} catch (IOException e) {
			OptimiseMod.LOGGER.warn("Could not read optimise.properties, using defaults", e);
			return;
		}
		espPlayers = bool(props, "espPlayers", espPlayers);
		espHostile = bool(props, "espHostile", espHostile);
		espPassive = bool(props, "espPassive", espPassive);
		espItems = bool(props, "espItems", espItems);
		espContainers = bool(props, "espContainers", espContainers);
		espWaypoints = bool(props, "espWaypoints", espWaypoints);
		targetBox = bool(props, "targetBox", targetBox);
		espRange = num(props, "espRange", espRange, 16, 96);
		containerRange = num(props, "containerRange", containerRange, 16, 64);
		hudInfo = bool(props, "hudInfo", hudInfo);
		hudKeystrokes = bool(props, "hudKeystrokes", hudKeystrokes);
		hudArmor = bool(props, "hudArmor", hudArmor);
		hudEffects = bool(props, "hudEffects", hudEffects);
		hudStock = bool(props, "hudStock", hudStock);
		hudCooldown = bool(props, "hudCooldown", hudCooldown);
		lowHealthFlash = bool(props, "lowHealthFlash", lowHealthFlash);
		autoTool = bool(props, "autoTool", autoTool);
		autoSprint = bool(props, "autoSprint", autoSprint);
		autoEat = bool(props, "autoEat", autoEat);
		zoomEnabled = bool(props, "zoomEnabled", zoomEnabled);
		fullbright = bool(props, "fullbright", fullbright);
		autoTotem = bool(props, "autoTotem", autoTotem);
		comboCounter = bool(props, "comboCounter", comboCounter);
		reachDisplay = bool(props, "reachDisplay", reachDisplay);
		trapEnabled = bool(props, "trapEnabled", trapEnabled);
		trapType = num(props, "trapType", trapType, 0, 3);
		trapRadius = num(props, "trapRadius", trapRadius, 1, 4);
		trapAlert = bool(props, "trapAlert", trapAlert);
		trapActivate = bool(props, "trapActivate", trapActivate);
		trapThrow = bool(props, "trapThrow", trapThrow);
		trapCooldown = num(props, "trapCooldown", trapCooldown, 1, 10);
		trapX = plain(props, "trapX", trapX);
		trapY = plain(props, "trapY", trapY);
		trapZ = plain(props, "trapZ", trapZ);
		leverX = plain(props, "leverX", leverX);
		leverY = plain(props, "leverY", leverY);
		leverZ = plain(props, "leverZ", leverZ);
		farmMonitor = bool(props, "farmMonitor", farmMonitor);
		farmRadius = num(props, "farmRadius", farmRadius, 8, 48);
		farmX = plain(props, "farmX", farmX);
		farmY = plain(props, "farmY", farmY);
		farmZ = plain(props, "farmZ", farmZ);
		autoBoneMeal = bool(props, "autoBoneMeal", autoBoneMeal);
		autoReplant = bool(props, "autoReplant", autoReplant);
		autoMlg = bool(props, "autoMlg", autoMlg);
		worldLookingAt = bool(props, "worldLookingAt", worldLookingAt);
		worldDayCounter = bool(props, "worldDayCounter", worldDayCounter);
		worldMobDensity = bool(props, "worldMobDensity", worldMobDensity);
		builder = bool(props, "builder", builder);
		builderPacing = num(props, "builderPacing", builderPacing, 1, 10);
		hudEnabled = bool(props, "hudEnabled", hudEnabled);
	}

	public static void save() {
		Properties props = new Properties();
		props.setProperty("espPlayers", Boolean.toString(espPlayers));
		props.setProperty("espHostile", Boolean.toString(espHostile));
		props.setProperty("espPassive", Boolean.toString(espPassive));
		props.setProperty("espItems", Boolean.toString(espItems));
		props.setProperty("espContainers", Boolean.toString(espContainers));
		props.setProperty("espWaypoints", Boolean.toString(espWaypoints));
		props.setProperty("targetBox", Boolean.toString(targetBox));
		props.setProperty("espRange", Integer.toString(espRange));
		props.setProperty("containerRange", Integer.toString(containerRange));
		props.setProperty("hudInfo", Boolean.toString(hudInfo));
		props.setProperty("hudKeystrokes", Boolean.toString(hudKeystrokes));
		props.setProperty("hudArmor", Boolean.toString(hudArmor));
		props.setProperty("hudEffects", Boolean.toString(hudEffects));
		props.setProperty("hudStock", Boolean.toString(hudStock));
		props.setProperty("hudCooldown", Boolean.toString(hudCooldown));
		props.setProperty("lowHealthFlash", Boolean.toString(lowHealthFlash));
		props.setProperty("autoTool", Boolean.toString(autoTool));
		props.setProperty("autoSprint", Boolean.toString(autoSprint));
		props.setProperty("autoEat", Boolean.toString(autoEat));
		props.setProperty("zoomEnabled", Boolean.toString(zoomEnabled));
		props.setProperty("fullbright", Boolean.toString(fullbright));
		props.setProperty("autoTotem", Boolean.toString(autoTotem));
		props.setProperty("comboCounter", Boolean.toString(comboCounter));
		props.setProperty("reachDisplay", Boolean.toString(reachDisplay));
		props.setProperty("trapEnabled", Boolean.toString(trapEnabled));
		props.setProperty("trapType", Integer.toString(trapType));
		props.setProperty("trapRadius", Integer.toString(trapRadius));
		props.setProperty("trapAlert", Boolean.toString(trapAlert));
		props.setProperty("trapActivate", Boolean.toString(trapActivate));
		props.setProperty("trapThrow", Boolean.toString(trapThrow));
		props.setProperty("trapCooldown", Integer.toString(trapCooldown));
		props.setProperty("trapX", Integer.toString(trapX));
		props.setProperty("trapY", Integer.toString(trapY));
		props.setProperty("trapZ", Integer.toString(trapZ));
		props.setProperty("leverX", Integer.toString(leverX));
		props.setProperty("leverY", Integer.toString(leverY));
		props.setProperty("leverZ", Integer.toString(leverZ));
		props.setProperty("farmMonitor", Boolean.toString(farmMonitor));
		props.setProperty("farmRadius", Integer.toString(farmRadius));
		props.setProperty("farmX", Integer.toString(farmX));
		props.setProperty("farmY", Integer.toString(farmY));
		props.setProperty("farmZ", Integer.toString(farmZ));
		props.setProperty("autoBoneMeal", Boolean.toString(autoBoneMeal));
		props.setProperty("autoReplant", Boolean.toString(autoReplant));
		props.setProperty("autoMlg", Boolean.toString(autoMlg));
		props.setProperty("worldLookingAt", Boolean.toString(worldLookingAt));
		props.setProperty("worldDayCounter", Boolean.toString(worldDayCounter));
		props.setProperty("worldMobDensity", Boolean.toString(worldMobDensity));
		props.setProperty("builder", Boolean.toString(builder));
		props.setProperty("builderPacing", Integer.toString(builderPacing));
		props.setProperty("hudEnabled", Boolean.toString(hudEnabled));
		try {
			Files.createDirectories(FILE.getParent());
			try (var writer = Files.newBufferedWriter(FILE)) {
				props.store(writer, "Optimise");
			}
		} catch (IOException e) {
			OptimiseMod.LOGGER.warn("Could not write optimise.properties", e);
		}
	}

	/** Quick keys H / K / G / B / T mirror their dashboard switches. */
	public static void handleQuickKeys() {
		if (OptimiseMod.espKey != null && OptimiseMod.espKey.consumeClick()) {
			espPlayers = !espPlayers;
			save();
		}
		if (OptimiseMod.hudKey != null && OptimiseMod.hudKey.consumeClick()) {
			hudEnabled = !hudEnabled;
			save();
		}
		if (OptimiseMod.autoToolKey != null && OptimiseMod.autoToolKey.consumeClick()) {
			autoTool = !autoTool;
			save();
		}
		if (OptimiseMod.builderKey != null && OptimiseMod.builderKey.consumeClick()) {
			builder = !builder;
			save();
		}
		if (OptimiseMod.trapKey != null && OptimiseMod.trapKey.consumeClick()) {
			trapEnabled = !trapEnabled;
			save();
		}
	}

	private static boolean bool(Properties props, String key, boolean fallback) {
		String value = props.getProperty(key);
		return value == null ? fallback : Boolean.parseBoolean(value);
	}

	private static int num(Properties props, String key, int fallback, int min, int max) {
		int value = plain(props, key, fallback);
		return Math.max(min, Math.min(max, value));
	}

	private static int plain(Properties props, String key, int fallback) {
		String value = props.getProperty(key);
		if (value == null) {
			return fallback;
		}
		try {
			return Integer.parseInt(value.trim());
		} catch (NumberFormatException e) {
			return fallback;
		}
	}
}
