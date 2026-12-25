package asura.client.bind;

import asura.client.modules.Module;
import asura.client.modules.ModuleManager;
import asura.client.modules.setting.BindSetting;
import asura.client.modules.setting.Setting;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class BindManager {
	private BindManager() {
	}

	public static void onKey(int key, int action) {
		if (key == GLFW.GLFW_KEY_UNKNOWN || key < 0) {
			return;
		}
		handleInput(false, key, action);
	}

	public static void onMouse(int button, int action) {
		if (button < 0) {
			return;
		}
		handleInput(true, button, action);
	}

	private static void handleInput(boolean mouse, int code, int action) {
		if (action != GLFW.GLFW_PRESS && action != GLFW.GLFW_RELEASE) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		boolean inWorld = mc.screen == null && mc.player != null;

		for (Module module : ModuleManager.all()) {
			if (action == GLFW.GLFW_PRESS && inWorld && module.enabled) {
				for (Setting<?> setting : module.settings) {
					if (setting instanceof BindSetting bs && (mouse ? bs.bind().matchesMouse(code) : bs.bind().matchesKeyboard(code))) {
						bs.fire();
					}
				}
			}
			Bind bind = module.bind;
			boolean matches = mouse ? bind.matchesMouse(code) : bind.matchesKeyboard(code);
			if (!matches) {
				continue;
			}
			if (bind.mode() == Bind.Mode.TOGGLE) {
				if (action == GLFW.GLFW_PRESS && inWorld) {
					module.toggle();
				}
			} else {
				if (action == GLFW.GLFW_PRESS && inWorld) {
					if (!module.enabled) {
						module.setEnabled(true);
						bind.setHeldActive(true);
					}
				} else if (action == GLFW.GLFW_RELEASE && bind.isHeldActive()) {
					bind.setHeldActive(false);
					module.setEnabled(false);
				}
			}
		}
	}
}
