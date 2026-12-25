package asura.client.mixin;

import asura.client.modules.impl.combat.AimAssistModule;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class AimMinecraftMixin {
	@Inject(method = "runTick", at = @At("HEAD"), require = 0)
	private void asura$aimFrame(boolean advanceGameTime, CallbackInfo ci) {
		AimAssistModule.frameFromTick();
	}
}
