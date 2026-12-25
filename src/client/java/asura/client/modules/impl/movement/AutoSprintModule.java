package asura.client.modules.impl.movement;

import asura.client.modules.Category;
import asura.client.modules.Module;
import asura.client.modules.ModuleManager;
import asura.client.modules.impl.combat.TriggerBotModule;
import asura.client.modules.setting.BooleanSetting;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;

public final class AutoSprintModule extends Module {
	public final BooleanSetting keepSprint = add(new BooleanSetting("Keep Sprint", false));
	public final BooleanSetting inWater = add(new BooleanSetting("In Water", false));

	public AutoSprintModule() {
		super("AutoSprint", "Automatically sprints while moving", Category.MOVEMENT);
	}

	public static AutoSprintModule instance() {
		return ModuleManager.get(AutoSprintModule.class);
	}

	public static void onMoveInput(KeyboardInput input) {
		AutoSprintModule mod = instance();
		if (mod == null || !mod.enabled) {
			return;
		}
		Input cur = input.keyPresses;
		if (!cur.sprint()) {
			input.keyPresses = new Input(cur.forward(), cur.backward(), cur.left(), cur.right(), cur.jump(), cur.shift(), true);
		}
	}

	public static boolean shouldKeepSprint() {
		AutoSprintModule mod = instance();
		return mod != null && mod.enabled && mod.keepSprint.get() && !TriggerBotModule.isResettingSprint();
	}

	@Override
	protected void onTick() {
		if (mc.player != null && inWater.get() && mc.player.isUnderWater() && mc.player.input.hasForwardImpulse()) {
			mc.player.setSwimming(true);
		}
	}
}
