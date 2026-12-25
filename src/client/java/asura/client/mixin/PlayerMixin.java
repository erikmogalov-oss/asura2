package asura.client.mixin;

import asura.client.modules.impl.movement.AutoSprintModule;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Player.class)
public abstract class PlayerMixin {
	@Redirect(
		method = "causeExtraKnockback",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;multiply(DDD)Lnet/minecraft/world/phys/Vec3;")
	)
	private Vec3 asura$keepVelocity(Vec3 vec, double x, double y, double z) {
		if ((Object) this == Minecraft.getInstance().player && AutoSprintModule.shouldKeepSprint()) {
			return vec;
		}
		return vec.multiply(x, y, z);
	}

	@Redirect(
		method = "causeExtraKnockback",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setSprinting(Z)V")
	)
	private void asura$keepSprint(Player player, boolean sprinting) {
		if ((Object) this == Minecraft.getInstance().player && !sprinting && AutoSprintModule.shouldKeepSprint()) {
			return;
		}
		player.setSprinting(sprinting);
	}
}
