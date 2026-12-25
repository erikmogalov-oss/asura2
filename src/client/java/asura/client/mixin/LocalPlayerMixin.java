package asura.client.mixin;

import asura.client.modules.impl.combat.TriggerBotModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
	@Inject(method = "aiStep", at = @At("HEAD"))
	private void asura$preMovement(CallbackInfo ci) {
		if ((Object) this == Minecraft.getInstance().player) {
			TriggerBotModule.onPreMovement();
		}
	}

	@Inject(method = "isSprintingPossible", at = @At("RETURN"), cancellable = true)
	private void asura$canSprint(boolean allowShallowWater, CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this == Minecraft.getInstance().player && cir.getReturnValueZ() && TriggerBotModule.shouldBlockSprint()) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void asura$postTick(CallbackInfo ci) {
		if ((Object) this == Minecraft.getInstance().player) {
			TriggerBotModule.onPostTick();
		}
	}
}
