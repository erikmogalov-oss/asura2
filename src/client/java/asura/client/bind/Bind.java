package asura.client.bind;

import asura.client.config.ConfigManager;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.Locale;
import org.lwjgl.glfw.GLFW;

public final class Bind {
	public enum Mode {
		TOGGLE("Toggle"),
		HOLD("Hold");

		public final String label;

		Mode(String label) {
			this.label = label;
		}
	}

	private int key = GLFW.GLFW_KEY_UNKNOWN;
	private boolean mouse;
	private Mode mode = Mode.TOGGLE;
	private transient boolean heldActive;
	public transient float listenAnim;
	public transient float modeAnim;
	public transient float bindHover;
	public transient float modeHover;

	public boolean isUnbound() {
		return key < 0;
	}

	public int key() {
		return key;
	}

	public boolean isMouse() {
		return mouse;
	}

	public Mode mode() {
		return mode;
	}

	public boolean isHeldActive() {
		return heldActive;
	}

	public void setHeldActive(boolean heldActive) {
		this.heldActive = heldActive;
	}

	public void setKeyboard(int keyCode) {
		if (keyCode == GLFW.GLFW_KEY_UNKNOWN || keyCode < 0) {
			clear();
			return;
		}
		if (this.mouse || this.key != keyCode) {
			this.key = keyCode;
			this.mouse = false;
			this.heldActive = false;
			ConfigManager.markDirty();
		}
	}

	public void setMouse(int button) {
		if (button < 0) {
			clear();
			return;
		}
		if (!this.mouse || this.key != button) {
			this.key = button;
			this.mouse = true;
			this.heldActive = false;
			ConfigManager.markDirty();
		}
	}

	public void setMode(Mode mode) {
		if (mode != null && this.mode != mode) {
			this.mode = mode;
			this.heldActive = false;
			ConfigManager.markDirty();
		}
	}

	public void snapAnims() {
		this.modeAnim = mode == Mode.HOLD ? 1f : 0f;
	}

	public void cycleMode() {
		setMode(mode == Mode.TOGGLE ? Mode.HOLD : Mode.TOGGLE);
	}

	public void clear() {
		if (!isUnbound() || mouse || heldActive) {
			this.key = GLFW.GLFW_KEY_UNKNOWN;
			this.mouse = false;
			this.heldActive = false;
			ConfigManager.markDirty();
		}
	}

	public boolean matchesKeyboard(int keyCode) {
		return !mouse && !isUnbound() && key == keyCode;
	}

	public boolean matchesMouse(int button) {
		return mouse && !isUnbound() && key == button;
	}

	public String label() {
		if (isUnbound()) {
			return "None";
		}
		if (mouse) {
			return switch (key) {
				case GLFW.GLFW_MOUSE_BUTTON_LEFT -> "LMB";
				case GLFW.GLFW_MOUSE_BUTTON_RIGHT -> "RMB";
				case GLFW.GLFW_MOUSE_BUTTON_MIDDLE -> "MMB";
				default -> "M" + (key + 1);
			};
		}
		return keyboardName(key);
	}

	public String serializeKey() {
		if (isUnbound()) {
			return "none";
		}
		InputConstants.Type type = mouse ? InputConstants.Type.MOUSE : InputConstants.Type.KEYSYM;
		return type.getOrCreate(key).getName();
	}

	public void deserializeKey(String raw) {
		if (raw == null || raw.isBlank() || raw.equalsIgnoreCase("none")) {
			clear();
			return;
		}
		String trimmed = raw.trim();
		try {
			InputConstants.Key mcKey = InputConstants.getKey(trimmed);
			if (mcKey == InputConstants.UNKNOWN || mcKey.getValue() < 0) {
				clear();
			} else if (mcKey.getType() == InputConstants.Type.MOUSE) {
				setMouse(mcKey.getValue());
			} else if (mcKey.getType() == InputConstants.Type.KEYSYM) {
				setKeyboard(mcKey.getValue());
			} else {
				clear();
			}
			return;
		} catch (IllegalArgumentException ignored) {
		}
		try {
			InputConstants.Key mcKey = InputConstants.getKey("key.keyboard." + trimmed.toLowerCase(Locale.ROOT));
			if (mcKey != InputConstants.UNKNOWN && mcKey.getValue() >= 0) {
				setKeyboard(mcKey.getValue());
				return;
			}
		} catch (IllegalArgumentException ignored) {
		}
		clear();
	}

	private static String keyboardName(int key) {
		if (key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) {
			return String.valueOf((char) ('A' + (key - GLFW.GLFW_KEY_A)));
		}
		if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) {
			return String.valueOf((char) ('0' + (key - GLFW.GLFW_KEY_0)));
		}
		if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F25) {
			return "F" + (key - GLFW.GLFW_KEY_F1 + 1);
		}
		if (key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_9) {
			return "Num" + (key - GLFW.GLFW_KEY_KP_0);
		}
		return switch (key) {
			case GLFW.GLFW_KEY_SPACE -> "Space";
			case GLFW.GLFW_KEY_TAB -> "Tab";
			case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> "Enter";
			case GLFW.GLFW_KEY_BACKSPACE -> "Back";
			case GLFW.GLFW_KEY_DELETE -> "Del";
			case GLFW.GLFW_KEY_INSERT -> "Ins";
			case GLFW.GLFW_KEY_HOME -> "Home";
			case GLFW.GLFW_KEY_END -> "End";
			case GLFW.GLFW_KEY_PAGE_UP -> "PgUp";
			case GLFW.GLFW_KEY_PAGE_DOWN -> "PgDn";
			case GLFW.GLFW_KEY_CAPS_LOCK -> "Caps";
			case GLFW.GLFW_KEY_LEFT_SHIFT -> "LShift";
			case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RShift";
			case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCtrl";
			case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCtrl";
			case GLFW.GLFW_KEY_LEFT_ALT -> "LAlt";
			case GLFW.GLFW_KEY_RIGHT_ALT -> "RAlt";
			case GLFW.GLFW_KEY_LEFT_SUPER -> "LSuper";
			case GLFW.GLFW_KEY_RIGHT_SUPER -> "RSuper";
			case GLFW.GLFW_KEY_UP -> "Up";
			case GLFW.GLFW_KEY_DOWN -> "Down";
			case GLFW.GLFW_KEY_LEFT -> "Left";
			case GLFW.GLFW_KEY_RIGHT -> "Right";
			case GLFW.GLFW_KEY_GRAVE_ACCENT -> "`";
			case GLFW.GLFW_KEY_MINUS -> "-";
			case GLFW.GLFW_KEY_EQUAL -> "=";
			case GLFW.GLFW_KEY_LEFT_BRACKET -> "[";
			case GLFW.GLFW_KEY_RIGHT_BRACKET -> "]";
			case GLFW.GLFW_KEY_BACKSLASH -> "\\";
			case GLFW.GLFW_KEY_SEMICOLON -> ";";
			case GLFW.GLFW_KEY_APOSTROPHE -> "'";
			case GLFW.GLFW_KEY_COMMA -> ",";
			case GLFW.GLFW_KEY_PERIOD -> ".";
			case GLFW.GLFW_KEY_SLASH -> "/";
			default -> {
				String glfwName = GLFW.glfwGetKeyName(key, 0);
				if (glfwName != null && !glfwName.isBlank()) {
					yield glfwName.toUpperCase(Locale.ROOT);
				}
				String mcName = InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
				String ascii = mcName.replaceAll("[^\\x20-\\x7E]", "").trim();
				yield ascii.isEmpty() ? ("K" + key) : ascii;
			}
		};
	}
}
