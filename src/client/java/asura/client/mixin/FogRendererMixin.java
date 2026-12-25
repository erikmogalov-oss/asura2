package asura.client.mixin;

import asura.client.modules.impl.render.AmbienceModule;
import java.nio.ByteBuffer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
	@Shadow
	protected abstract void updateBuffer(ByteBuffer buffer, int offset, Vector4f color, float envStart, float envEnd, float distStart, float distEnd, float skyEnd, float cloudEnd);

	@Inject(method = "computeFogColor", at = @At("RETURN"), cancellable = true)
	private void asura$computeFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, CallbackInfoReturnable<Vector4f> cir) {
		AmbienceModule mod = AmbienceModule.instance();
		if (mod != null && mod.isFogEnabled()) {
			int rgb = mod.fogColor.getRgb();
			float r = ((rgb >> 16) & 0xFF) / 255.0f;
			float g = ((rgb >> 8) & 0xFF) / 255.0f;
			float b = (rgb & 0xFF) / 255.0f;
			cir.setReturnValue(new Vector4f(r, g, b, 1.0f));
		}
	}

	@Redirect(
		method = "setupFog",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/fog/FogRenderer;updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"
		)
	)
	private void asura$updateFogBuffer(FogRenderer instance, ByteBuffer buffer, int offset, Vector4f color, float envStart, float envEnd, float distStart, float distEnd, float skyEnd, float cloudEnd) {
		AmbienceModule mod = AmbienceModule.instance();
		if (mod != null && mod.isFogEnabled()) {
			int rgb = mod.fogColor.getRgb();
			float r = ((rgb >> 16) & 0xFF) / 255.0f;
			float g = ((rgb >> 8) & 0xFF) / 255.0f;
			float b = (rgb & 0xFF) / 255.0f;
			float dist = mod.fogDistance.getFloat();
			this.updateBuffer(buffer, offset, new Vector4f(r, g, b, 1.0f), Float.MAX_VALUE, Float.MAX_VALUE, 2.0f, dist, dist, dist);
			return;
		}
		this.updateBuffer(buffer, offset, color, envStart, envEnd, distStart, distEnd, skyEnd, cloudEnd);
	}
}
