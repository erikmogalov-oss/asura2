package asura.client.mixin;

import asura.client.modules.impl.combat.AimAssistModule;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class ВAimEntityMixin {
	@Inject(method = "turn", at = @At("HEAD"), cancellable = true, require = 0)
	private void asura$aimTurn(double yRot, double xRot, CallbackInfo ci) {
		if (AimAssistModule.blockUser && (Object) this == Minecraft.getInstance().player) {
			ci.cancel();
		}
	}
}
