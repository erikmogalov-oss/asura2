package asura.client.render.font;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.io.IOException;
import java.io.InputStreamReader;
import net.minecraft.resources.Identifier;

public final class MsdfFont {
	public record Glyph(float advance, float left, float top, float right, float bottom, float u0, float v0, float u1, float v1, boolean visible) {
	}

	private static final Glyph EMPTY = new Glyph(0.3f, 0, 0, 0, 0, 0, 0, 0, 0, false);

	public static final float BASELINE = 0.8f;
	public static final float RANGE_PX = 6f;

	private static final int CACHE = 256;

	private final Int2ObjectOpenHashMap<Glyph> glyphs = new Int2ObjectOpenHashMap<>();
	private final java.util.LinkedHashMap<String, TextLayout> layouts = new java.util.LinkedHashMap<>(CACHE, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(java.util.Map.Entry<String, TextLayout> eldest) {
			return size() > CACHE;
		}
	};
	public final Identifier texture;

	private MsdfFont(Identifier texture, String json) {
		this.texture = texture;
		JsonObject root = JsonParser.parseString(json).getAsJsonObject();
		float w = root.get("width").getAsFloat();
		float h = root.get("height").getAsFloat();
		for (var element : root.getAsJsonArray("glyphs")) {
			JsonArray a = element.getAsJsonArray();
			float advance = a.get(1).getAsFloat();
			Glyph glyph = a.size() < 10 ? new Glyph(advance, 0, 0, 0, 0, 0, 0, 0, 0, false)
				: new Glyph(advance, a.get(2).getAsFloat(), a.get(3).getAsFloat(), a.get(4).getAsFloat(), a.get(5).getAsFloat(),
				a.get(6).getAsFloat() / w, a.get(7).getAsFloat() / h, a.get(8).getAsFloat() / w, a.get(9).getAsFloat() / h, true);
			glyphs.put(a.get(0).getAsInt(), glyph);
		}
	}

	public static MsdfFont load(Identifier texture, String resource) {
		try (var in = MsdfFont.class.getResourceAsStream(resource)) {
			return new MsdfFont(texture, new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	public Glyph glyph(int codePoint) {
		Glyph glyph = glyphs.get(codePoint);
		return glyph != null ? glyph : glyphs.getOrDefault(63, EMPTY);
	}

	public TextLayout layout(String text) {
		return layouts.computeIfAbsent(text, t -> TextLayout.build(this, t));
	}

	public float width(String text, float size) {
		return layout(text).width() * size;
	}
}
