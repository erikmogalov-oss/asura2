package asura.client.modules.setting;

import asura.client.bind.Bind;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class BindSetting extends Setting<Bind> {
	private final Runnable action;

	public BindSetting(String name, Runnable action) {
		super(name, new Bind());
		this.action = action;
	}

	public Bind bind() {
		return value;
	}

	public void fire() {
		action.run();
	}

	@Override
	public void reset() {
		value.clear();
	}

	@Override
	public JsonElement serialize() {
		return new JsonPrimitive(value.serializeKey());
	}

	@Override
	public void deserialize(JsonElement element) {
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
			value.deserializeKey(element.getAsString());
		}
	}
}
