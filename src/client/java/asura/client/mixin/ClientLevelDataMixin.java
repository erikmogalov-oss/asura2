package asura.client.mixin;

import asura.client.modules.impl.render.AmbienceModule;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.ClientLevelData.class)
public abstract class ClientLevelDataMixin {
	@Shadow
	private long dayTime;

	@Inject(method = "setDayTime", at = @At("HEAD"), cancellable = true)
	private void asura$setDayTime(long time, CallbackInfo ci) {
		AmbienceModule mod = AmbienceModule.instance();
		if (mod != null && mod.isTimeEnabled()) {
			this.dayTime = mod.dayTimeTicks();
			ci.cancel();
		}
	}
}
