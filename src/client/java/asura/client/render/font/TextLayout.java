package asura.client.render.font;

public record TextLayout(float[] quads, float width) {
	static TextLayout build(MsdfFont font, String text) {
		float[] data = new float[text.length() * 16];
		int n = 0;
		float cursor = 0f;
		for (int i = 0; i < text.length(); i = text.offsetByCodePoints(i, 1)) {
			MsdfFont.Glyph g = font.glyph(text.codePointAt(i));
			if (g.visible()) {
				data[n++] = cursor + g.left();
				data[n++] = MsdfFont.BASELINE + g.top();
				data[n++] = cursor + g.right();
				data[n++] = MsdfFont.BASELINE + g.bottom();
				data[n++] = g.u0();
				data[n++] = g.v0();
				data[n++] = g.u1();
				data[n++] = g.v1();
			}
			cursor += g.advance();
		}
		return new TextLayout(java.util.Arrays.copyOf(data, n), cursor);
	}
}
