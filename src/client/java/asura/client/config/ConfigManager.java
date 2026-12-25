package asura.client.config;

import asura.client.bind.Bind;
import asura.client.gui.ClickGuiScreen;
import asura.client.hud.HudElement;
import asura.client.hud.HudManager;
import asura.client.modules.Category;
import asura.client.modules.Module;
import asura.client.modules.ModuleManager;
import asura.client.modules.setting.Setting;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;

public final class ConfigManager {
	public record ConfigInfo(String name, int enabledCount, int bindCount, long lastModifiedMs) {
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path ROOT_DIR = FabricLoader.getInstance().getConfigDir().resolve("asura");
	private static final Path CONFIGS_DIR = ROOT_DIR.resolve("configs");
	private static final Path STATE_FILE = ROOT_DIR.resolve("state.json");
	private static final String DEFAULT_NAME = "default";
	private static final long AUTO_SAVE_INTERVAL_NS = 5_000_000_000L;

	private static final List<ConfigInfo> CACHED_LIST = new ArrayList<>();
	private static String activeName = DEFAULT_NAME;
	private static boolean dirty;
	private static boolean stateDirty;
	private static boolean suppressDirty;
	private static boolean initialized;
	private static long lastSaveNs = System.nanoTime();

	private ConfigManager() {
	}

	public static void init() {
		if (initialized) {
			return;
		}
		initialized = true;
		ensureDirs();
		loadState();
		if (Files.exists(configFile(activeName))) {
			load(activeName);
		} else {
			save(activeName);
		}
		refreshList();

		lastSaveNs = System.nanoTime();
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			long now = System.nanoTime();
			if ((dirty || stateDirty) && now - lastSaveNs >= AUTO_SAVE_INTERVAL_NS) {
				saveIfDirty();
			}
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> saveIfDirty());
	}

	public static void markDirty() {
		if (!suppressDirty) {
			dirty = true;
		}
	}

	public static void markStateDirty() {
		if (!suppressDirty) {
			stateDirty = true;
		}
	}

	public static void saveIfDirty() {
		lastSaveNs = System.nanoTime();
		if (dirty) {
			save(activeName);
		}
		if (stateDirty) {
			saveState();
		}
	}

	public static String activeName() {
		return activeName;
	}

	public static Path configsDir() {
		return CONFIGS_DIR;
	}

	public static List<ConfigInfo> list() {
		return Collections.unmodifiableList(CACHED_LIST);
	}

	public static void refreshList() {
		ensureDirs();
		List<ConfigInfo> out = new ArrayList<>();
		try (Stream<Path> stream = Files.list(CONFIGS_DIR)) {
			stream.filter(Files::isRegularFile)
				.filter(p -> p.getFileName().toString().endsWith(".json"))
				.forEach(path -> {
					String fileName = path.getFileName().toString();
					String name = fileName.substring(0, fileName.length() - 5);
					out.add(readSummary(name, path));
				});
		} catch (IOException ignored) {
		}
		out.sort(Comparator
			.comparing((ConfigInfo info) -> !info.name().equalsIgnoreCase(activeName))
			.thenComparing(info -> info.name().toLowerCase(Locale.ROOT)));
		CACHED_LIST.clear();
		CACHED_LIST.addAll(out);
	}

	public static boolean save() {
		return save(activeName);
	}

	public static boolean save(String rawName) {
		String name = sanitizeName(rawName);
		if (name.isEmpty()) {
			return false;
		}
		ensureDirs();
		JsonObject root = new JsonObject();
		root.addProperty("version", 1);

		JsonObject modulesObj = new JsonObject();
		for (Module module : ModuleManager.all()) {
			JsonObject modObj = new JsonObject();
			modObj.addProperty("enabled", module.enabled);
			modObj.addProperty("expanded", module.expanded);

			JsonObject bindObj = new JsonObject();
			bindObj.addProperty("key", module.bind.serializeKey());
			bindObj.addProperty("mode", module.bind.mode().name());
			modObj.add("bind", bindObj);

			JsonObject settingsObj = new JsonObject();
			for (Setting<?> setting : module.settings) {
				settingsObj.add(setting.name, setting.serialize());
			}
			modObj.add("settings", settingsObj);
			modulesObj.add(module.name, modObj);
		}
		root.add("modules", modulesObj);

		JsonObject hudObj = new JsonObject();
		for (HudElement element : HudManager.all()) {
			JsonObject posObj = new JsonObject();
			posObj.addProperty("x", element.x());
			posObj.addProperty("y", element.y());
			hudObj.add(element.id, posObj);
		}
		root.add("hud", hudObj);

		try {
			Files.writeString(configFile(name), GSON.toJson(root));
			activeName = name;
			dirty = false;
			lastSaveNs = System.nanoTime();
			saveState();
			refreshList();
			return true;
		} catch (IOException ignored) {
			return false;
		}
	}

	public static boolean load(String rawName) {
		String name = sanitizeName(rawName);
		if (name.isEmpty()) {
			return false;
		}
		Path file = configFile(name);
		if (!Files.exists(file)) {
			return false;
		}
		JsonObject root;
		try {
			JsonElement parsed = JsonParser.parseString(Files.readString(file));
			if (!parsed.isJsonObject()) {
				return false;
			}
			root = parsed.getAsJsonObject();
		} catch (Exception ignored) {
			return false;
		}

		suppressDirty = true;
		try {
			for (Module module : ModuleManager.all()) {
				module.resetToDefaults();
			}
			for (HudElement element : HudManager.all()) {
				element.resetPosition();
			}
			JsonObject modulesObj = root.has("modules") && root.get("modules").isJsonObject()
				? root.getAsJsonObject("modules")
				: null;
			if (modulesObj != null) {
				for (Module module : ModuleManager.all()) {
					JsonElement modEl = findIgnoreCase(modulesObj, module.name);
					if (modEl == null || !modEl.isJsonObject()) {
						continue;
					}
					JsonObject modObj = modEl.getAsJsonObject();
					if (modObj.has("expanded") && modObj.get("expanded").isJsonPrimitive()) {
						module.setExpanded(modObj.get("expanded").getAsBoolean());
					}
					if (modObj.has("bind") && modObj.get("bind").isJsonObject()) {
						JsonObject bindObj = modObj.getAsJsonObject("bind");
						if (bindObj.has("key") && bindObj.get("key").isJsonPrimitive()) {
							module.bind.deserializeKey(bindObj.get("key").getAsString());
						}
						if (bindObj.has("mode") && bindObj.get("mode").isJsonPrimitive()) {
							try {
								module.bind.setMode(Bind.Mode.valueOf(bindObj.get("mode").getAsString().toUpperCase(Locale.ROOT)));
							} catch (IllegalArgumentException ignored) {
							}
						}
						module.bind.snapAnims();
					}
					if (modObj.has("settings") && modObj.get("settings").isJsonObject()) {
						JsonObject settingsObj = modObj.getAsJsonObject("settings");
						for (Setting<?> setting : module.settings) {
							JsonElement valEl = findIgnoreCase(settingsObj, setting.name);
							if (valEl != null) {
								setting.deserialize(valEl);
							}
						}
					}
					if (modObj.has("enabled") && modObj.get("enabled").isJsonPrimitive()) {
						module.setEnabled(modObj.get("enabled").getAsBoolean());
					}
				}
			}
			JsonObject hudObj = root.has("hud") && root.get("hud").isJsonObject()
				? root.getAsJsonObject("hud")
				: null;
			if (hudObj != null) {
				for (HudElement element : HudManager.all()) {
					JsonElement el = findIgnoreCase(hudObj, element.id);
					if (el == null || !el.isJsonObject()) {
						continue;
					}
					JsonObject posObj = el.getAsJsonObject();
					float hx = posObj.has("x") && posObj.get("x").isJsonPrimitive() ? posObj.get("x").getAsFloat() : element.defaultX;
					float hy = posObj.has("y") && posObj.get("y").isJsonPrimitive() ? posObj.get("y").getAsFloat() : element.defaultY;
					element.setPosition(hx, hy);
					element.snapAnim();
				}
			}
			activeName = name;
			dirty = false;
			saveState();
			refreshList();
			return true;
		} finally {
			suppressDirty = false;
		}
	}

	public static boolean create(String rawName) {
		String name = sanitizeName(rawName);
		if (name.isEmpty()) {
			return false;
		}
		return save(name);
	}

	public static boolean delete(String rawName) {
		String name = sanitizeName(rawName);
		if (name.isEmpty()) {
			return false;
		}
		Path file = configFile(name);
		if (!Files.exists(file)) {
			return false;
		}
		try {
			Files.deleteIfExists(file);
		} catch (IOException ignored) {
			return false;
		}
		refreshList();
		if (activeName.equalsIgnoreCase(name)) {
			if (!CACHED_LIST.isEmpty()) {
				load(CACHED_LIST.get(0).name());
			} else {
				resetAll();
				save(DEFAULT_NAME);
			}
		}
		return true;
	}

	public static void resetAll() {
		suppressDirty = true;
		try {
			for (Module module : ModuleManager.all()) {
				module.resetToDefaults();
			}
			for (HudElement element : HudManager.all()) {
				element.resetPosition();
			}
		} finally {
			suppressDirty = false;
		}
		markDirty();
	}

	public static void saveState() {
		ensureDirs();
		JsonObject state = new JsonObject();
		state.addProperty("activeConfig", activeName);
		state.addProperty("guiCategory", ClickGuiScreen.selectedCategory().name());
		state.addProperty("guiScroll", ClickGuiScreen.savedScroll());
		try {
			Files.writeString(STATE_FILE, GSON.toJson(state));
			stateDirty = false;
		} catch (IOException ignored) {
		}
	}

	private static void loadState() {
		if (!Files.exists(STATE_FILE)) {
			return;
		}
		suppressDirty = true;
		try {
			JsonElement parsed = JsonParser.parseString(Files.readString(STATE_FILE));
			if (!parsed.isJsonObject()) {
				return;
			}
			JsonObject state = parsed.getAsJsonObject();
			if (state.has("activeConfig") && state.get("activeConfig").isJsonPrimitive()) {
				String candidate = sanitizeName(state.get("activeConfig").getAsString());
				if (!candidate.isEmpty()) {
					activeName = candidate;
				}
			}
			if (state.has("guiCategory") && state.get("guiCategory").isJsonPrimitive()) {
				try {
					ClickGuiScreen.setSelectedCategory(Category.valueOf(state.get("guiCategory").getAsString()));
				} catch (IllegalArgumentException ignored) {
				}
			}
			if (state.has("guiScroll") && state.get("guiScroll").isJsonPrimitive()) {
				ClickGuiScreen.setSavedScroll(state.get("guiScroll").getAsFloat());
			}
			stateDirty = false;
		} catch (Exception ignored) {
		} finally {
			suppressDirty = false;
		}
	}

	private static ConfigInfo readSummary(String name, Path path) {
		int enabledCount = 0;
		int bindCount = 0;
		long modified = 0L;
		try {
			modified = Files.getLastModifiedTime(path).toMillis();
			JsonElement parsed = JsonParser.parseString(Files.readString(path));
			if (parsed.isJsonObject()) {
				JsonObject root = parsed.getAsJsonObject();
				if (root.has("modules") && root.get("modules").isJsonObject()) {
					for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("modules").entrySet()) {
						if (!entry.getValue().isJsonObject()) {
							continue;
						}
						JsonObject mod = entry.getValue().getAsJsonObject();
						if (mod.has("enabled") && mod.get("enabled").isJsonPrimitive() && mod.get("enabled").getAsBoolean()) {
							enabledCount++;
						}
						if (mod.has("bind") && mod.get("bind").isJsonObject()) {
							JsonObject bind = mod.getAsJsonObject("bind");
							if (bind.has("key") && bind.get("key").isJsonPrimitive()) {
								String key = bind.get("key").getAsString();
								if (!key.isBlank() && !key.equalsIgnoreCase("none")) {
									bindCount++;
								}
							}
						}
					}
				}
			}
		} catch (Exception ignored) {
		}
		return new ConfigInfo(name, enabledCount, bindCount, modified);
	}

	private static JsonElement findIgnoreCase(JsonObject obj, String key) {
		if (obj.has(key)) {
			return obj.get(key);
		}
		for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
			if (entry.getKey().equalsIgnoreCase(key)) {
				return entry.getValue();
			}
		}
		return null;
	}

	private static void ensureDirs() {
		try {
			Files.createDirectories(CONFIGS_DIR);
		} catch (IOException ignored) {
		}
	}

	private static Path configFile(String name) {
		return CONFIGS_DIR.resolve(name + ".json");
	}

	public static String sanitizeName(String raw) {
		if (raw == null) {
			return "";
		}
		String cleaned = raw.trim().replaceAll("[^a-zA-Z0-9._ -]", "");
		while (cleaned.startsWith(".")) {
			cleaned = cleaned.substring(1);
		}
		if (cleaned.length() > 32) {
			cleaned = cleaned.substring(0, 32);
		}
		return cleaned.trim();
	}
}
