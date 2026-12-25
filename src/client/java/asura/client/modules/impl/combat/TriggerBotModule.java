package asura.client.modules.impl.combat;

import asura.client.modules.Category;
import asura.client.modules.Module;
import asura.client.modules.ModuleManager;
import asura.client.modules.impl.display.TargetHudModule;
import asura.client.modules.setting.BooleanSetting;
import asura.client.modules.setting.ModeSetting;
import asura.client.modules.setting.MultiSetting;
import asura.client.modules.setting.NumberSetting;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class TriggerBotModule extends Module {
	public final MultiSetting targets = add(new MultiSetting("Targets", List.of("Players", "Naked", "Hostile"), "Players", "Naked", "Hostile", "Peaceful"));
	public final NumberSetting distance = add(new NumberSetting("Distance", 3.0, 0.5, 6.0, 0.1));
	public final BooleanSetting onlyCrit = add(new BooleanSetting("Only Crit", true));
	public final BooleanSetting smartCrit = add(new BooleanSetting("Smart Crit", false), onlyCrit::get);
	public final ModeSetting cooldownMode = add(new ModeSetting("Cooldown", "Speed", "Slow", "Speed", "Custom"));
	public final NumberSetting timeCooldown = add(new NumberSetting("Time Offset", 0.0, -1.0, 1.0, 0.5), () -> cooldownMode.is("Custom"));
	public final NumberSetting attackCooldown = add(new NumberSetting("Attack CD", 1.0, 0.0, 1.0, 0.01), () -> cooldownMode.is("Custom"));
	public final BooleanSetting randomDelay = add(new BooleanSetting("Random Delay", false));
	public final ModeSetting sprintMode = add(new ModeSetting("Sprint", "Norm", "Hvh", "Norm", "Legit", "Super", "None"));
	public final MultiSetting options = add(new MultiSetting("Options", List.of("Shield Break", "Shield Drop", "Eat Attack", "Ignore Walls"), "Shield Break", "Shield Drop", "Eat Attack", "Ignore Walls"));

	private LivingEntity target;
	private int savedSlot = -1;
	private long lastShieldBreakMs;
	private boolean preparedCrit;
	private int lastAttackAge;
	private int lastAttackDelta;
	private int tapTicksLeft;
	private int tapCooldown;
	private int holdSprintTicks;

	public TriggerBotModule() {
		super("TriggerBot", "Automatically attacks looked-at targets", Category.COMBAT);
	}

	@Override
	protected void onDisable() {
		restoreSlot();
		target = null;
		preparedCrit = false;
		tapTicksLeft = 0;
		tapCooldown = 0;
		holdSprintTicks = 0;
	}

	public static TriggerBotModule instance() {
		return ModuleManager.get(TriggerBotModule.class);
	}

	public static void onPreMovement() {
		TriggerBotModule mod = instance();
		if (mod != null && mod.enabled) {
			mod.preMovement();
		}
	}

	public static void onMoveInput(KeyboardInput input) {
		TriggerBotModule mod = instance();
		if (mod != null && mod.enabled) {
			mod.handleMoveInput(input);
		}
	}

	public static boolean shouldBlockSprint() {
		TriggerBotModule mod = instance();
		return mod != null && mod.enabled && mod.checkBlockSprint();
	}

	public static boolean isResettingSprint() {
		TriggerBotModule mod = instance();
		return mod != null
			&& mod.enabled
			&& mod.target != null
			&& !mod.sprintMode.is("None")
			&& (mod.sprintMode.is("Hvh") || (!mod.mc.player.onGround() && (mod.sprintMode.is("Super") || mod.preparedCrit)));
	}

	public static void onPostTick() {
		TriggerBotModule mod = instance();
		if (mod != null && mod.enabled) {
			mod.postTick();
		}
	}

	private void preMovement() {
		preparedCrit = false;
		if (tapCooldown > 0) {
			tapCooldown--;
		}

		if (mc.player == null || mc.level == null || mc.screen != null || !mc.player.isAlive()) {
			restoreSlot();
			target = null;
			return;
		}

		target = findCrosshairTarget();
		if (target == null) {
			restoreSlot();
			return;
		}

		preparedCrit = canPrepareCrit();

		int axeSlot = findHotbarAxe();
		long nowMs = System.currentTimeMillis();
		if (options.isSelected("Shield Break")
			&& nowMs - lastShieldBreakMs >= 300L
			&& axeSlot != -1
			&& isTargetBlocking(target)) {
			Inventory inv = mc.player.getInventory();
			if (inv.getSelectedItem().is(ItemTags.AXES)) {
				if (isLookingAtTarget(target)) {
					if (options.isSelected("Shield Drop") && isUsingShield()) {
						mc.gameMode.releaseUsingItem(mc.player);
					}
					performAttack(target);
					lastShieldBreakMs = nowMs;
					preparedCrit = false;
				}
			} else {
				if (savedSlot == -1) {
					savedSlot = inv.getSelectedSlot();
				}
				inv.setSelectedSlot(axeSlot);
			}
		} else {
			restoreSlot();
		}

		if (preparedCrit && options.isSelected("Shield Drop") && isUsingShield()) {
			mc.gameMode.releaseUsingItem(mc.player);
		}
	}

	private void postTick() {
		if (mc.player == null || !mc.player.isAlive() || target == null) {
			return;
		}
		if (canAttackNow() && isLookingAtTarget(target)) {
			if (sprintMode.is("Hvh")) {
				mc.player.setSprinting(false);
				mc.player.sendIsSprintingIfNeeded();
			}
			if (options.isSelected("Shield Drop") && isUsingShield()) {
				mc.gameMode.releaseUsingItem(mc.player);
			}
			performAttack(target);
		}
	}

	private void handleMoveInput(KeyboardInput input) {
		if (mc.player == null || !sprintMode.is("Legit")) {
			holdSprintTicks = 0;
		}
		if (mc.player == null || sprintMode.is("None")) {
			tapTicksLeft = 0;
			return;
		}

		if (holdSprintTicks > 0) {
			holdSprintTicks--;
			LocalPlayer p = mc.player;
			if (p.onGround() || p.isInWater() || p.isInLava() || p.onClimbable() || p.isFallFlying() || p.getAbilities().flying) {
				holdSprintTicks = 0;
			}
		}
		if (holdSprintTicks <= 0 && (target == null || isCritSuppressed())) {
			tapTicksLeft = 0;
			return;
		}
		Input cur = input.keyPresses;
		boolean sprint = cur.sprint();
		boolean forward = cur.forward();

		if (sprintMode.is("Super")) {
			if (!mc.player.onGround()) {
				sprint = false;
				if (mc.player.isSprinting()) {
					forward = false;
				}
			}
		} else if (!mc.player.onGround() && preparedCrit) {
			if (sprintMode.is("Legit")) {

				sprint = false;

				if (tapTicksLeft <= 0 && tapCooldown <= 0 && mc.player.isSprinting()) {
					tapTicksLeft = ThreadLocalRandom.current().nextInt(100) < 80 ? 1 : 2;
					tapCooldown = 7 + ThreadLocalRandom.current().nextInt(4);
				}
				if (tapTicksLeft > 0) {
					forward = false;
					tapTicksLeft--;
				}
			} else if (sprintMode.is("Norm")) {
				if (mc.player.isSprinting()) {
					mc.player.setSprinting(false);
				}
				sprint = false;
			}
		} else {
			tapTicksLeft = 0;
		}

		if (holdSprintTicks > 0 && !mc.player.isSprinting()) {
			sprint = false;
		}

		if (!sprint || !forward) {
			input.keyPresses = new Input(forward, cur.backward(), cur.left(), cur.right(), cur.jump(), cur.shift(), sprint);
			float forwardImpulse = (forward == cur.backward()) ? 0.0f : (forward ? 1.0f : -1.0f);
			Vec2 prev = input.getMoveVector();
			input.moveVector = new Vec2(prev.x, forwardImpulse);
		}
	}

	private boolean checkBlockSprint() {
		return target != null
			&& sprintMode.is("Norm")
			&& !mc.player.onGround()
			&& preparedCrit;
	}

	private boolean canPrepareCrit() {
		if (mc.player == null || isTargetBlocking(target)) {
			return false;
		}
		if (mc.player.isUsingItem() && (!options.isSelected("Shield Drop") || !isUsingShield()) && !options.isSelected("Eat Attack")) {
			return false;
		}
		if (onlyCrit.get() && !isCritSuppressed()) {
			boolean allowCrit = !smartCrit.get() || mc.options.keyJump.isDown();
			if (allowCrit && !willCritNextTick() && !canCritNow()) {
				return false;
			}
		}
		return isCooldownReady(1.0f, !shouldWaitForCrit());
	}

	private boolean canAttackNow() {
		if (mc.player == null || isTargetBlocking(target)) {
			return false;
		}
		if (mc.player.isUsingItem() && !options.isSelected("Eat Attack")) {
			return false;
		}
		if (shouldWaitForCrit() && !canCritNow() && (!sprintMode.is("None") && !sprintMode.is("Hvh") || !canCritNow())) {
			return false;
		}
		if (randomDelay.get()) {
			int ageDelta = mc.player.tickCount - lastAttackAge;
			if (ageDelta == lastAttackDelta && ThreadLocalRandom.current().nextBoolean()) {
				return false;
			}
		}
		return isCooldownReady(0.0f, !shouldWaitForCrit() || preparedCrit);
	}

	private boolean shouldWaitForCrit() {
		if (mc.player == null || mc.player.isFallFlying() || isCritSuppressed()) {
			return false;
		}
		return onlyCrit.get() && (!smartCrit.get() || mc.options.keyJump.isDown());
	}

	private boolean canCritNow() {
		return mc.player != null && !mc.player.onGround() && mc.player.fallDistance > 0.0 && !isCritSuppressed();
	}

	private boolean willCritNextTick() {
		if (mc.player == null || mc.player.onGround() || isCritSuppressed()) {
			return false;
		}
		double nextVy = (mc.player.getDeltaMovement().y - 0.08) * 0.98;
		return nextVy < 0.0 || mc.player.fallDistance > 0.0;
	}

	private boolean isCritSuppressed() {
		LocalPlayer p = mc.player;
		if (p == null) {
			return true;
		}
		return p.hasEffect(MobEffects.BLINDNESS)
			|| p.hasEffect(MobEffects.LEVITATION)
			|| isInsideCobweb(p)
			|| p.isUnderWater()
			|| p.isSwimming()
			|| p.isInLava()
			|| p.onClimbable()
			|| p.getAbilities().flying;
	}

	private boolean isInsideCobweb(LocalPlayer p) {
		AABB box = p.getBoundingBox();
		BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
		BlockPos max = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
		for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
			if (mc.level.getBlockState(pos).is(Blocks.COBWEB)) {
				return true;
			}
		}
		return false;
	}

	private boolean isCooldownReady(float tickLead, boolean requireExactFull) {
		LocalPlayer p = mc.player;
		if (p == null) {
			return false;
		}
		if (cooldownMode.is("Speed")) {
			return !isCritSuppressed() && !p.onGround()
				? p.getAttackStrengthScale(0.5f) > 0.9f
				: p.getAttackStrengthScale(0.5f) >= 1.0f;
		}
		if (cooldownMode.is("Custom")) {
			return p.getAttackStrengthScale(timeCooldown.getFloat() + tickLead) >= attackCooldown.getFloat();
		}
		return requireExactFull && !p.isUnderWater()
			? p.getAttackStrengthScale(tickLead) >= 1.0f
			: p.getAttackStrengthScale(1.0f + tickLead) >= 1.0f;
	}

	private void performAttack(LivingEntity entity) {
		if (mc.gameMode == null || mc.player == null) {
			return;
		}
		mc.gameMode.attack(mc.player, entity);
		if (sprintMode.is("Legit") && !mc.player.onGround() && !mc.player.isSprinting()) {
			holdSprintTicks = 40;
		}
		mc.player.swing(InteractionHand.MAIN_HAND);
		lastAttackDelta = mc.player.tickCount - lastAttackAge;
		lastAttackAge = mc.player.tickCount;
		TargetHudModule.setExternalTarget(entity);
	}

	private LivingEntity findCrosshairTarget() {
		if (mc.crosshairPickEntity instanceof LivingEntity direct && isValidTarget(direct) && isLookingAtTarget(direct)) {
			return direct;
		}
		double range = distance.get();
		Vec3 eye = mc.player.getEyePosition(1.0f);
		Vec3 dir = mc.player.getViewVector(1.0f);
		Vec3 end = eye.add(dir.scale(range));
		double bestDistSq = wallLimitSq(eye, end);

		LivingEntity best = null;
		for (Entity entity : mc.level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living) || !isValidTarget(living)) {
				continue;
			}
			AABB box = living.getBoundingBox().inflate(living.getPickRadius());
			if (box.contains(eye)) {
				return living;
			}
			var hit = box.clip(eye, end);
			if (hit.isPresent()) {
				double dSq = eye.distanceToSqr(hit.get());
				if (dSq < bestDistSq && dSq <= range * range) {
					bestDistSq = dSq;
					best = living;
				}
			}
		}
		return best;
	}

	private boolean isLookingAtTarget(LivingEntity entity) {
		double range = distance.get();
		Vec3 eye = mc.player.getEyePosition(1.0f);
		Vec3 dir = mc.player.getViewVector(1.0f);
		Vec3 end = eye.add(dir.scale(range));
		double limitSq = wallLimitSq(eye, end);

		AABB box = entity.getBoundingBox().inflate(entity.getPickRadius());
		if (box.contains(eye)) {
			return true;
		}
		var hit = box.clip(eye, end);
		if (hit.isEmpty()) {
			return false;
		}
		double dSq = eye.distanceToSqr(hit.get());
		return dSq < limitSq && dSq <= range * range;
	}

	private double wallLimitSq(Vec3 eye, Vec3 end) {
		if (options.isSelected("Ignore Walls") || mc.level == null) {
			return Double.MAX_VALUE;
		}
		BlockHitResult blockHit = mc.level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
		return blockHit.getType() != HitResult.Type.MISS ? eye.distanceToSqr(blockHit.getLocation()) : Double.MAX_VALUE;
	}

	private boolean isValidTarget(LivingEntity entity) {
		if (entity == null || entity == mc.player || !entity.isAlive() || entity.getHealth() <= 0f || entity instanceof ArmorStand) {
			return false;
		}
		if (entity instanceof AbstractClientPlayer player) {
			boolean armored = hasAnyArmor(player);
			return armored ? targets.isSelected("Players") : targets.isSelected("Naked");
		}
		if (entity instanceof Enemy) {
			return targets.isSelected("Hostile");
		}
		if (entity instanceof Animal || entity instanceof WaterAnimal) {
			return targets.isSelected("Peaceful");
		}
		return false;
	}

	private static boolean hasAnyArmor(AbstractClientPlayer player) {
		return !player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
			|| !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
			|| !player.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
			|| !player.getItemBySlot(EquipmentSlot.FEET).isEmpty();
	}

	private boolean isTargetBlocking(LivingEntity entity) {
		if (mc.player == null || !entity.isUsingItem() || !entity.getUseItem().is(Items.SHIELD)) {
			return false;
		}
		Vec3 diff = mc.player.getBoundingBox().getCenter().subtract(entity.getEyePosition());
		float yawToPlayer = (float) (Math.toDegrees(Math.atan2(diff.z, diff.x)) - 90.0);
		return Math.abs(Mth.wrapDegrees(entity.getYRot() - yawToPlayer)) < 60.0f;
	}

	private boolean isUsingShield() {
		return mc.player != null && mc.player.isUsingItem() && mc.player.getUseItem().is(Items.SHIELD);
	}

	private int findHotbarAxe() {
		if (mc.player == null) {
			return -1;
		}
		Inventory inv = mc.player.getInventory();
		for (int i = 0; i < 9; i++) {
			ItemStack stack = inv.getItem(i);
			if (!stack.isEmpty() && stack.is(ItemTags.AXES)) {
				return i;
			}
		}
		return -1;
	}

	private void restoreSlot() {
		if (savedSlot != -1 && mc.player != null) {
			mc.player.getInventory().setSelectedSlot(savedSlot);
		}
		savedSlot = -1;
	}

	public static Minecraft minecraft() {
		return Minecraft.getInstance();
	}
}
