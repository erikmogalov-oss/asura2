package asura.client.alt;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

import net.fabricmc.loader.api.FabricLoader;

public final class AltManager {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("asura-alts.txt");
	private static final List<String> ALTS = new ArrayList<>();
	private static String selected;

	private AltManager() {
	}

	public static void load() {
		ALTS.clear();
		try {
			if (Files.exists(FILE)) {
				ALTS.addAll(new LinkedHashSet<>(Files.readAllLines(FILE, StandardCharsets.UTF_8)));
			}
		} catch (IOException ignored) {
			// The screen remains usable when the optional profile file cannot be read.
		}
		ALTS.removeIf(AltManager::invalidName);
		if (selected == null || !ALTS.contains(selected)) {
			selected = ALTS.isEmpty() ? null : ALTS.get(0);
		}
	}

	public static List<String> all() {
		return List.copyOf(ALTS);
	}

	public static String selected() {
		return selected;
	}

	public static boolean add(String name) {
		String clean = name == null ? "" : name.trim();
		if (invalidName(clean) || ALTS.contains(clean)) {
			return false;
		}
		ALTS.add(clean);
		selected = clean;
		save();
		return true;
	}

	public static void select(String name) {
		if (ALTS.contains(name)) {
			selected = name;
			save();
		}
	}

	public static void remove(String name) {
		if (!ALTS.remove(name)) {
			return;
		}
		if (name != null && name.equals(selected)) {
			selected = ALTS.isEmpty() ? null : ALTS.get(0);
		}
		save();
	}

	private static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.write(FILE, ALTS, StandardCharsets.UTF_8);
		} catch (IOException ignored) {
		}
	}

	private static boolean invalidName(String name) {
		return name == null || name.isBlank() || name.length() > 16 || !name.matches("[A-Za-z0-9_]+" );
	}
}
