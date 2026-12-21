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

	// --- PvP ---
	public static boolean comboCounter = true;
	public static boolean reachDisplay = true;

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
		comboCounter = bool(props, "comboCounter", comboCounter);
		reachDisplay = bool(props, "reachDisplay", reachDisplay);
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
		props.setProperty("comboCounter", Boolean.toString(comboCounter));
		props.setProperty("reachDisplay", Boolean.toString(reachDisplay));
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

	/** Quick keys H / K / G / B mirror their dashboard switches. */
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
	}

	private static boolean bool(Properties props, String key, boolean fallback) {
		String value = props.getProperty(key);
		return value == null ? fallback : Boolean.parseBoolean(value);
	}

	private static int num(Properties props, String key, int fallback, int min, int max) {
		String value = props.getProperty(key);
		if (value == null) {
			return fallback;
		}
		try {
			return Math.max(min, Math.min(max, Integer.parseInt(value.trim())));
		} catch (NumberFormatException e) {
			return fallback;
		}
	}
}
