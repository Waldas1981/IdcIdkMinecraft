package dev.optimise.config;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Properties;

/**
 * Plain properties file, created with defaults the first time the game runs.
 * Kept deliberately simple - a proper config screen can come later.
 */
public final class ModConfig {

	public static boolean espEnabled = true;
	public static boolean hudEnabled = true;
	public static boolean autoToolEnabled = true;

	/** RGB, no alpha. */
	public static int espColour = 0xFF4040;
	public static double espRange = 64.0;
	public static int hudColour = 0xFFFFFF;
	/** Client ticks between auto-builder placements. */
	public static int builderPacing = 3;

	private ModConfig() {
	}

	public static void load() {
		File file = new File("config/optimise.properties");
		Properties props = new Properties();

		if (file.exists()) {
			try (InputStream in = new FileInputStream(file)) {
				props.load(in);
			} catch (Exception e) {
				System.err.println("[optimise] could not read config, using defaults: " + e);
			}
		}

		espEnabled = Boolean.parseBoolean(props.getProperty("esp", "true"));
		hudEnabled = Boolean.parseBoolean(props.getProperty("hud", "true"));
		autoToolEnabled = Boolean.parseBoolean(props.getProperty("autoTool", "true"));
		espColour = parseColour(props.getProperty("espColour", "FF4040"));
		espRange = Double.parseDouble(props.getProperty("espRange", "64"));
		hudColour = parseColour(props.getProperty("hudColour", "FFFFFF"));
		builderPacing = Math.max(1, Integer.parseInt(props.getProperty("builderPacing", "3")));

		if (!file.exists()) {
			save(file, props);
		}
	}

	private static void save(File file, Properties props) {
		try {
			//noinspection ResultOfMethodCallIgnored
			file.getParentFile().mkdirs();
			try (OutputStream out = new FileOutputStream(file)) {
				props.store(out, "Optimise configuration");
			}
		} catch (Exception e) {
			System.err.println("[optimise] could not write config: " + e);
		}
	}

	private static int parseColour(String text) {
		try {
			return (int) Long.parseLong(text.trim(), 16) & 0xFFFFFF;
		} catch (NumberFormatException e) {
			return 0xFFFFFF;
		}
	}
}
