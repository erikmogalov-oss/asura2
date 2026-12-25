package asura.client.modules.impl.combat;

import asura.client.modules.Category;
import asura.client.modules.Module;
import asura.client.modules.ModuleManager;
import asura.client.modules.setting.BindSetting;
import asura.client.modules.setting.BooleanSetting;
import asura.client.modules.setting.ModeSetting;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.phys.Vec2;

public final class SwapModule extends Module {
	private static final int LEGIT_TICKS = 5;
	private static final int LEGIT_SWAP_AT = 2;

	public final ModeSetting mode = add(new ModeSetting("Mode", "Both", "To Totem", "To Head", "Both"));
	public final BooleanSetting legit = add(new BooleanSetting("Legit", true));
	public final BindSetting swapBind = add(new BindSetting("Swap Key", this::onSwapKey));

	private int legitLeft;

	public SwapModule() {
		super("Swap", "Swaps head and totem in offhand by key", Category.COMBAT);
	}

	public static SwapModule instance() {
		return ModuleManager.get(SwapModule.class);
	}

	public static void onMoveInput(KeyboardInput input) {
		SwapModule mod = instance();
		if (mod != null && mod.enabled && mod.legitLeft > 0) {
			mod.freeze(input);
		}
	}

	@Override
	protected void onDisable() {
		legitLeft = 0;
	}

	@Override
	protected void onTick() {
		if (legitLeft <= 0) {
			return;
		}
		if (mc.player == null || !mc.player.isAlive()) {
			legitLeft = 0;
			return;
		}
		legitLeft--;
		if (legitLeft == LEGIT_TICKS - LEGIT_SWAP_AT) {
			swap();
		}
	}

	private void freeze(KeyboardInput input) {
		Input cur = input.keyPresses;
		input.keyPresses = new Input(false, false, false, false, false, cur.shift(), false);
		input.moveVector = new Vec2(0f, 0f);
		if (mc.player != null && mc.player.isSprinting()) {
			mc.player.setSprinting(false);
		}
	}

	private void onSwapKey() {
		if (mc.player == null || mc.gameMode == null || mc.screen != null || !mc.player.isAlive() || legitLeft > 0) {
			return;
		}
		if (legit.get()) {
			legitLeft = LEGIT_TICKS;
		} else {
			swap();
		}
	}

	private void swap() {
		if (mc.player == null || mc.gameMode == null || mc.screen != null) {
			return;
		}
		ItemStack off = mc.player.getOffhandItem();
		boolean toTotem;
		if (mode.is("To Totem")) {
			toTotem = true;
		} else if (mode.is("To Head")) {
			toTotem = false;
		} else {
			toTotem = !isTotem(off);
		}
		if (toTotem ? isTotem(off) : isHead(off)) {
			return;
		}
		Inventory inv = mc.player.getInventory();
		int found = -1;
		for (int i = 0; i < 36; i++) {
			ItemStack stack = inv.getItem(i);
			if (!stack.isEmpty() && (toTotem ? isTotem(stack) : isHead(stack))) {
				found = i;
				break;
			}
		}
		if (found == -1) {
			return;
		}
		int slot = found < 9 ? found + 36 : found;
		mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, slot, 40, ClickType.SWAP, mc.player);
	}

	private static boolean isTotem(ItemStack stack) {
		return stack.is(Items.TOTEM_OF_UNDYING);
	}

	private static boolean isHead(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
		return equippable != null && equippable.slot() == EquipmentSlot.HEAD;
	}
}
