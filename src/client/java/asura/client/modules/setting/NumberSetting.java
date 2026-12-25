package asura.client.modules.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class NumberSetting extends Setting<Double> {
	public final double defaultValue;
	public final double min;
	public final double max;
	public final double step;

	public NumberSetting(String name, double value, double min, double max, double step) {
		super(name, value);
		this.min = min;
		this.max = max;
		this.step = step;
		set(value);
		this.defaultValue = this.value;
		anim = fraction();
	}

	public void set(double v) {
		double snapped = Math.round((v - min) / step) * step + min;
		double clamped = Math.max(min, Math.min(max, snapped));
		if (value == null || Double.compare(value, clamped) != 0) {
			value = clamped;
			changed();
		}
	}

	public float fraction() {
		return (float) ((value - min) / (max - min));
	}

	public float getFloat() {
		return value.floatValue();
	}

	public int getInt() {
		return (int) Math.round(value);
	}

	public int decimals() {
		String s = Double.toString(step);
		int dot = s.indexOf('.');
		if (dot < 0 || s.endsWith(".0")) {
			return 0;
		}
		return s.length() - dot - 1;
	}

	@Override
	public void reset() {
		set(defaultValue);
	}

	@Override
	public JsonElement serialize() {
		return new JsonPrimitive(value);
	}

	@Override
	public void deserialize(JsonElement element) {
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
			set(element.getAsDouble());
		}
	}
}
