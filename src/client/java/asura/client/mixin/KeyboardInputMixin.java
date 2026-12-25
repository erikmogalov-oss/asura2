package asura.client.mixin;

import asura.client.modules.impl.combat.SwapModule;
import asura.client.modules.impl.combat.TriggerBotModule;
import asura.client.modules.impl.movement.AutoSprintModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void asura$onInputTick(CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && mc.player.input == (Object) this) {
			AutoSprintModule.onMoveInput((KeyboardInput) (Object) this);
			TriggerBotModule.onMoveInput((KeyboardInput) (Object) this);
			SwapModule.onMoveInput((KeyboardInput) (Object) this);
		}
	}
}
