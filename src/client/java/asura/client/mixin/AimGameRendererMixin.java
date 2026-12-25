package asura.client.mixin;

import asura.client.modules.impl.combat.AimAssistModule;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class AimGameRendererMixin {
	@Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At("HEAD"), require = 0)
	private void asura$aimRender(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
		AimAssistModule.frameFromRenderer(deltaTracker.getGameTimeDeltaPartialTick(false));
	}
}
