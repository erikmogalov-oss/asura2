package asura.client.render.font;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2f;
import asura.client.render.sdf.SdfPipelines;

public record MsdfTextRenderState(
	Matrix3x2f pose,
	MsdfFont font,
	TextLayout layout,
	float x,
	float y,
	float size,
	int color,
	@Nullable ScreenRectangle scissorArea,
	@Nullable ScreenRectangle bounds
) implements GuiElementRenderState {
	private static Object cachedView;
	private static TextureSetup cachedSetup;

	public static MsdfTextRenderState of(Matrix3x2f pose, MsdfFont font, String text, float x, float y, float size, int color, @Nullable ScreenRectangle scissor) {
		TextLayout layout = font.layout(text);
		int left = Mth.floor(x) - 2;
		int top = Mth.floor(y) - 2;
		ScreenRectangle area = new ScreenRectangle(left, top, Mth.ceil(layout.width() * size) + 4, Mth.ceil(size * 1.5f) + 4).transformMaxBounds(pose);
		return new MsdfTextRenderState(pose, font, layout, x, y, size, color, scissor, scissor == null ? area : scissor.intersection(area));
	}

	@Override
	public void buildVertices(VertexConsumer consumer) {
		float[] q = layout.quads();
		for (int i = 0; i < q.length; i += 8) {
			float x0 = x + q[i] * size;
			float y0 = y + q[i + 1] * size;
			float x1 = x + q[i + 2] * size;
			float y1 = y + q[i + 3] * size;
			vertex(consumer, x0, y0, q[i + 4], q[i + 5]);
			vertex(consumer, x0, y1, q[i + 4], q[i + 7]);
			vertex(consumer, x1, y1, q[i + 6], q[i + 7]);
			vertex(consumer, x1, y0, q[i + 6], q[i + 5]);
		}
	}

	@Override
	public RenderPipeline pipeline() {
		return SdfPipelines.TEXT;
	}

	@Override
	public TextureSetup textureSetup() {
		var view = Minecraft.getInstance().getTextureManager().getTexture(font.texture).getTextureView();
		if (view != cachedView) {
			cachedView = view;
			cachedSetup = TextureSetup.singleTexture(view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
		}
		return cachedSetup;
	}

	private void vertex(VertexConsumer consumer, float px, float py, float u, float v) {
		consumer.addVertexWith2DPose(pose, px, py).setUv(u, v).setColor(color);
	}
}
