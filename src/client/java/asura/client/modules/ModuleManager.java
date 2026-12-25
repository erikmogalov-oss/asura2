package asura.client.modules;

import asura.client.modules.impl.combat.AimAssistModule;
import asura.client.modules.impl.combat.SwapModule;
import asura.client.modules.impl.combat.TriggerBotModule;
import asura.client.modules.impl.display.BindsModule;
import asura.client.modules.impl.display.CooldownsModule;
import asura.client.modules.impl.display.PotionsModule;
import asura.client.modules.impl.display.TargetHudModule;
import asura.client.modules.impl.display.WatermarkModule;
import asura.client.modules.impl.movement.AutoSprintModule;
import asura.client.modules.impl.render.AmbienceModule;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class ModuleManager {
	private static final List<Module> MODULES = new ArrayList<>();
	private static final List<Module> VIEW = Collections.unmodifiableList(MODULES);

	private ModuleManager() {
	}

	public static void init() {
		MODULES.clear();
		asura.client.hud.HudManager.clear();
		register(new AimAssistModule());
		register(new AmbienceModule());
		register(new AutoSprintModule());
		register(new BindsModule());
		register(new CooldownsModule());
		register(new PotionsModule());
		register(new SwapModule());
		register(new TargetHudModule());
		register(new TriggerBotModule());
		register(new WatermarkModule());
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.player == null) {
				return;
			}
			for (Module module : MODULES) {
				module.tick();
			}
		});
	}

	public static void register(Module module) {
		MODULES.add(module);
		MODULES.sort(Comparator.comparing(m -> m.name.toLowerCase()));
	}

	public static List<Module> all() {
		return VIEW;
	}

	public static List<Module> of(Category category) {
		List<Module> out = new ArrayList<>();
		for (Module module : MODULES) {
			if (module.category == category) {
				out.add(module);
			}
		}
		return out;
	}

	public static <T extends Module> T get(Class<T> type) {
		for (Module module : MODULES) {
			if (module.getClass() == type) {
				return type.cast(module);
			}
		}
		return null;
	}
}
