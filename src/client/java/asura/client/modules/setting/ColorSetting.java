package asura.client.modules.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.Locale;

public final class ColorSetting extends Setting<Integer> {
	public final int defaultValue;
	public boolean open;
	private float hue;
	private float sat;
	private float val;

	public ColorSetting(String name, int rgb) {
		super(name, rgb & 0xFFFFFF);
		this.defaultValue = rgb & 0xFFFFFF;
		applyRgb(this.defaultValue);
	}

	public void setRgb(int rgb) {
		int masked = rgb & 0xFFFFFF;
		boolean same = value != null && value == masked;
		applyRgb(masked);
		if (!same) {
			changed();
		}
	}

	private void applyRgb(int rgb) {
		float r = ((rgb >> 16) & 0xFF) / 255f;
		float g = ((rgb >> 8) & 0xFF) / 255f;
		float b = (rgb & 0xFF) / 255f;
		float max = Math.max(r, Math.max(g, b));
		float min = Math.min(r, Math.min(g, b));
		float d = max - min;
		float h = 0f;
		if (d > 1e-6f) {
			if (max == r) {
				h = ((g - b) / d) % 6f;
			} else if (max == g) {
				h = (b - r) / d + 2f;
			} else {
				h = (r - g) / d + 4f;
			}
			h /= 6f;
			if (h < 0f) {
				h += 1f;
			}
		}
		hue = h;
		sat = max <= 0f ? 0f : d / max;
		val = max;
		value = rgb & 0xFFFFFF;
	}

	public void setHsb(float h, float s, float v) {
		hue = h - (float) Math.floor(h);
		sat = Math.max(0f, Math.min(1f, s));
		val = Math.max(0f, Math.min(1f, v));
		int next = hsvToRgb(hue, sat, val);
		if (value == null || value != next) {
			value = next;
			changed();
		}
	}

	public float hue() {
		return hue;
	}

	public float sat() {
		return sat;
	}

	public float val() {
		return val;
	}

	public int getRgb() {
		return value;
	}

	public int getArgb() {
		return 0xFF000000 | value;
	}

	@Override
	public void reset() {
		setRgb(defaultValue);
	}

	@Override
	public JsonElement serialize() {
		return new JsonPrimitive(String.format(Locale.ROOT, "#%06X", value));
	}

	@Override
	public void deserialize(JsonElement element) {
		if (element == null || !element.isJsonPrimitive()) {
			return;
		}
		var prim = element.getAsJsonPrimitive();
		if (prim.isNumber()) {
			setRgb(prim.getAsInt());
		} else if (prim.isString()) {
			String s = prim.getAsString().trim();
			if (s.startsWith("#")) {
				s = s.substring(1);
			} else if (s.startsWith("0x") || s.startsWith("0X")) {
				s = s.substring(2);
			}
			try {
				setRgb(Integer.parseInt(s, 16));
			} catch (NumberFormatException ignored) {
			}
		}
	}

	public static int hsvToRgb(float h, float s, float v) {
		float hh = (h - (float) Math.floor(h)) * 6f;
		int i = (int) hh;
		float f = hh - i;
		float p = v * (1f - s);
		float q = v * (1f - s * f);
		float t = v * (1f - s * (1f - f));
		float r;
		float g;
		float b;
		switch (i % 6) {
			case 0 -> {
				r = v;
				g = t;
				b = p;
			}
			case 1 -> {
				r = q;
				g = v;
				b = p;
			}
			case 2 -> {
				r = p;
				g = v;
				b = t;
			}
			case 3 -> {
				r = p;
				g = q;
				b = v;
			}
			case 4 -> {
				r = t;
				g = p;
				b = v;
			}
			default -> {
				r = v;
				g = p;
				b = q;
			}
		}
		return (Math.round(r * 255f) << 16) | (Math.round(g * 255f) << 8) | Math.round(b * 255f);
	}
}
