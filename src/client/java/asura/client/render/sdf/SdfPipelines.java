package asura.client.render.sdf;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import asura.client.render.GuiBlur;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class SdfPipelines {
	public static final VertexFormat FORMAT = VertexFormat.builder()
		.add("Position", VertexFormatElement.POSITION)
		.add("UV0", VertexFormatElement.UV0)
		.add("Color", VertexFormatElement.COLOR)
		.add("UV1", VertexFormatElement.UV1)
		.add("UV2", VertexFormatElement.UV2)
		.build();

	public static final VertexFormat TEXT_FORMAT = VertexFormat.builder()
		.add("Position", VertexFormatElement.POSITION)
		.add("UV0", VertexFormatElement.UV0)
		.add("Color", VertexFormatElement.COLOR)
		.build();

	public static final RenderPipeline TEXT = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
		.withLocation(id("pipeline/msdf_text"))
		.withVertexShader(id("core/msdf_text"))
		.withFragmentShader(id("core/msdf_text"))
		.withSampler("Sampler0")
		.withVertexFormat(TEXT_FORMAT, VertexFormat.Mode.QUADS)
		.withBlend(BlendFunction.TRANSLUCENT)
		.withCull(false)
		.build());

	public static final RenderPipeline SHADOW = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
		.withLocation(id("pipeline/sdf_shadow"))
		.withVertexShader(id("core/sdf_shadow"))
		.withFragmentShader(id("core/sdf_shadow"))
		.withVertexFormat(FORMAT, VertexFormat.Mode.QUADS)
		.withBlend(BlendFunction.TRANSLUCENT)
		.withCull(false)
		.build());

	public static final RenderPipeline GLASS = RenderPipelines.register(glassBuilder().build());

	public static final RenderPipeline RECT = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
		.withLocation(id("pipeline/sdf_rect"))
		.withVertexShader(id("core/sdf_rect"))
		.withFragmentShader(id("core/sdf_rect"))
		.withVertexFormat(FORMAT, VertexFormat.Mode.QUADS)
		.withBlend(BlendFunction.TRANSLUCENT)
		.withCull(false)
		.build());

	public static final RenderPipeline OUTLINE = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
		.withLocation(id("pipeline/sdf_outline"))
		.withVertexShader(id("core/sdf_rect"))
		.withFragmentShader(id("core/sdf_outline"))
		.withVertexFormat(FORMAT, VertexFormat.Mode.QUADS)
		.withBlend(BlendFunction.TRANSLUCENT)
		.withCull(false)
		.build());

	public static final RenderPipeline WHEEL = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
		.withLocation(id("pipeline/sdf_wheel"))
		.withVertexShader(id("core/sdf_rect"))
		.withFragmentShader(id("core/sdf_wheel"))
		.withVertexFormat(FORMAT, VertexFormat.Mode.QUADS)
		.withBlend(BlendFunction.TRANSLUCENT)
		.withCull(false)
		.build());

	public static final RenderPipeline GRADIENT = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
		.withLocation(id("pipeline/sdf_gradient"))
		.withVertexShader(id("core/sdf_rect"))
		.withFragmentShader(id("core/sdf_gradient"))
		.withVertexFormat(FORMAT, VertexFormat.Mode.QUADS)
		.withBlend(BlendFunction.TRANSLUCENT)
		.withCull(false)
		.build());

	public static final RenderPipeline HEAD = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
		.withLocation(id("pipeline/sdf_head"))
		.withVertexShader(id("core/sdf_rect"))
		.withFragmentShader(id("core/sdf_head"))
		.withSampler("Sampler0")
		.withVertexFormat(FORMAT, VertexFormat.Mode.QUADS)
		.withBlend(BlendFunction.TRANSLUCENT)
		.withCull(false)
		.build());

	private static RenderPipeline.Builder glassBuilder() {
		RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
			.withLocation(id("pipeline/sdf_glass"))
			.withVertexShader(id("core/sdf_glass"))
			.withFragmentShader(id("core/sdf_glass"))
			.withSampler("Sampler0")
			.withVertexFormat(FORMAT, VertexFormat.Mode.QUADS)
			.withBlend(BlendFunction.TRANSLUCENT)
			.withCull(false);
		if (GuiBlur.flipY()) {
			builder.withShaderDefine("FLIP_Y");
		}
		return builder;
	}

	private SdfPipelines() {
	}

	public static void init() {
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath("asura", path);
	}
}
