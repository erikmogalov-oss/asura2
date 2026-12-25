package asura.client.render.sdf;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2f;
import asura.client.render.GuiBlur;

public record SdfRectRenderState(
	Matrix3x2f pose,
	float x,
	float y,
	float width,
	float height,
	CornerRadii radii,
	int color,
	float fade,
	@Nullable ScreenRectangle scissorArea,
	@Nullable ScreenRectangle bounds,
	int kind
) implements GuiElementRenderState {
	public static final int RECT = 0;
	public static final int GLASS = 1;
	public static final int SHADOW = 2;
	public static final int OUTLINE = 3;
	public static final int WHEEL = 4;
	public static final int GRADIENT = 5;
	public static final float SHADOW_PADDING = 12f;
	private static final float PADDING = 1f;
	private static final float RADIUS_SCALE = 16f;
	private static final float FADE_SCALE = 10000f;

	public static SdfRectRenderState of(Matrix3x2f pose, float x, float y, float width, float height, CornerRadii radii, int color, float fade, @Nullable ScreenRectangle scissor, int kind) {
		float padding = kind == SHADOW ? SHADOW_PADDING : PADDING;
		int left = Mth.floor(x - padding);
		int top = Mth.floor(y - padding);
		ScreenRectangle area = new ScreenRectangle(left, top, Mth.ceil(x + width + padding) - left, Mth.ceil(y + height + padding) - top).transformMaxBounds(pose);
		return new SdfRectRenderState(pose, x, y, width, height, radii, color, fade, scissor, scissor == null ? area : scissor.intersection(area), kind);
	}

	@Override
	public void buildVertices(VertexConsumer consumer) {
		float padding = kind == SHADOW ? SHADOW_PADDING : PADDING;
		float x0 = x - padding;
		float y0 = y - padding;
		float x1 = x + width + padding;
		float y1 = y + height + padding;
		float hw = width / 2f + padding;
		float hh = height / 2f + padding;
		vertex(consumer, x0, y0, -hw, -hh);
		vertex(consumer, x0, y1, -hw, hh);
		vertex(consumer, x1, y1, hw, hh);
		vertex(consumer, x1, y0, hw, -hh);
	}

	@Override
	public RenderPipeline pipeline() {
		return switch (kind) {
			case GLASS -> SdfPipelines.GLASS;
			case SHADOW -> SdfPipelines.SHADOW;
			case OUTLINE -> SdfPipelines.OUTLINE;
			case WHEEL -> SdfPipelines.WHEEL;
			case GRADIENT -> SdfPipelines.GRADIENT;
			default -> SdfPipelines.RECT;
		};
	}

	@Override
	public TextureSetup textureSetup() {
		return kind == GLASS ? GuiBlur.setup() : TextureSetup.noTexture();
	}

	private void vertex(VertexConsumer consumer, float px, float py, float u, float v) {
		int uv2y = kind == GLASS ? Math.round(Mth.clamp(fade, 0f, 1f) * FADE_SCALE) : pack(radii.bottomLeft());
		consumer.addVertexWith2DPose(pose, px, py)
			.setUv(u, v)
			.setColor(color)
			.setUv1(pack(radii.topLeft()), pack(radii.topRight()))
			.setUv2(pack(radii.bottomRight()), uv2y);
	}

	private static int pack(float radius) {
		return Math.round(radius * RADIUS_SCALE);
	}
}
