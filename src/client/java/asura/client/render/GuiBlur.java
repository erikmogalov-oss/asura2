package asura.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.OptionalInt;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class GuiBlur {
	private static final int FIRST = 4;
	private static final int LEVELS = 3;
	private static final RenderPipeline BOX = pipeline("gui_down");
	private static final RenderPipeline DOWN = pipeline("gui_kawase_down");
	private static final RenderPipeline UP = pipeline("gui_kawase_up");

	private static final RenderTarget[] TARGETS = new RenderTarget[LEVELS];
	private static boolean requested;
	private static Object cachedView;
	private static TextureSetup cachedSetup;

	private static final boolean FLIP_Y = detectFlipY();

	private GuiBlur() {
	}

	public static boolean flipY() {
		return FLIP_Y;
	}

	private static boolean detectFlipY() {
		String override = System.getProperty("asura.blur.flip");
		if (override != null) {
			return Boolean.parseBoolean(override);
		}
		if (FabricLoader.getInstance().isModLoaded("vulkanmod")) {
			return true;
		}
		try {
			String backend = RenderSystem.getDevice().getBackendName();
			return backend != null && backend.toLowerCase(java.util.Locale.ROOT).contains("vulkan");
		} catch (Throwable ignored) {
			return false;
		}
	}

	public static void init() {
	}

	private static RenderPipeline pipeline(String name) {
		return RenderPipelines.register(RenderPipeline.builder()
			.withLocation(Identifier.fromNamespaceAndPath("asura", "pipeline/" + name))
			.withVertexShader(Identifier.withDefaultNamespace("core/screenquad"))
			.withFragmentShader(Identifier.fromNamespaceAndPath("asura", "post/" + name))
			.withSampler("InSampler")
			.withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
			.build());
	}

	public static void request() {
		requested = true;
		if (TARGETS[0] == null) {
			ensureTargets();
		}
	}

	public static void flush() {
		if (!requested) {
			return;
		}
		requested = false;
		update();
	}

	private static void ensureTargets() {
		Window window = Minecraft.getInstance().getWindow();
		for (int i = 0; i < LEVELS; i++) {
			int div = FIRST << i;
			int w = Math.max(1, window.getWidth() / div);
			int h = Math.max(1, window.getHeight() / div);
			RenderTarget target = TARGETS[i];
			if (target == null) {
				TARGETS[i] = new TextureTarget("asura_blur_" + i, w, h, false);
			} else if (target.width != w || target.height != h) {
				target.resize(w, h);
			}
		}
	}

	private static void update() {
		Minecraft mc = Minecraft.getInstance();
		ensureTargets();
		pass(BOX, mc.getMainRenderTarget().getColorTextureView(), TARGETS[0]);
		for (int i = 1; i < LEVELS; i++) {
			pass(DOWN, TARGETS[i - 1].getColorTextureView(), TARGETS[i]);
		}
		for (int i = LEVELS - 2; i >= 0; i--) {
			pass(UP, TARGETS[i + 1].getColorTextureView(), TARGETS[i]);
		}
	}

	private static void pass(RenderPipeline pipeline, GpuTextureView input, RenderTarget output) {
		var sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
		try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "asura blur", output.getColorTextureView(), OptionalInt.empty())) {
			pass.setPipeline(pipeline);
			pass.bindTexture("InSampler", input, sampler);
			pass.draw(0, 3);
		}
	}

	public static TextureSetup setup() {
		var view = TARGETS[0].getColorTextureView();
		if (view != cachedView) {
			cachedView = view;
			cachedSetup = TextureSetup.singleTexture(view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
		}
		return cachedSetup;
	}
}
