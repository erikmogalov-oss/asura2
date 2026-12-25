package asura.client.modules.impl.combat;

import asura.client.gui.ClickGuiScreen;
import asura.client.modules.Category;
import asura.client.modules.Module;
import asura.client.modules.ModuleManager;
import asura.client.modules.setting.BooleanSetting;
import asura.client.modules.setting.ModeSetting;
import asura.client.modules.setting.MultiSetting;
import asura.client.modules.setting.NumberSetting;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class AimAssistModule extends Module {
	private static final double RATE_PER_SPEED = 0.22;
	private static final double WIND_RATE = 2.5;
	private static final double VCAP_BASE = 150.0;
	private static final double VCAP_PER_SPEED = 12.0;
	private static final double TAU_MAX = 0.06;
	private static final double TAU_K_SIMPLE = 0.25;
	private static final double TAU_K_WIND = 0.6;
	private static final double FOLLOW_BASE = 0.55;
	private static final double FOLLOW_PER_SPEED = 0.012;
	private static final double FOLLOW_SMOOTH = 0.035;
	private static final double FOLLOW_MAX_VEL = 720.0;
	private static final double STICK_FULL = 12.0;
	private static final double STICK_BAND = 40.0;
	private static final double MAGNET = 0.5;
	private static final double MAGNET_ZONE = 8.0;
	private static final double YIELD_V0 = 30.0;
	private static final double YIELD_MAX = 0.85;
	private static final double YIELD_SMOOTH = 0.04;
	private static final double YIELD_ATTACK = 0.05;
	private static final double YIELD_RELEASE = 0.12;
	private static final long GRACE_NANOS = 120_000_000L;
	private static final double FOV_SOFT = 0.8;
	private static final double FOV_BAND = 45.0;

	public final MultiSetting targets = add(new MultiSetting("Targets", List.of("Players", "Mobs"), "Players", "Mobs", "Animals", "Crystals", "Villagers"));
	public final ModeSetting mode = add(new ModeSetting("Mode", "Simple", "Simple", "Wind"));
	public final NumberSetting speedYaw = add(new NumberSetting("Yaw Speed", 18.9, 1.0, 92.0, 0.1));
	public final NumberSetting speedPitch = add(new NumberSetting("Pitch Speed", 11.0, 1.0, 92.0, 0.1));
	public final NumberSetting prediction = add(new NumberSetting("Prediction", 0.0, 0.0, 5.0, 0.1));
	public final NumberSetting range = add(new NumberSetting("Range", 4.7, 1.0, 8.0, 0.1));
	public final ModeSetting aimPos = add(new ModeSetting("Aim Position", "Random", "Random", "Center"));
	public final NumberSetting fov = add(new NumberSetting("FOV", 150.0, 10.0, 360.0, 1.0));
	public final ModeSetting priority = add(new ModeSetting("Priority", "Mouse", "Mouse", "Distance", "Health"));
	public final BooleanSetting verticalAim = add(new BooleanSetting("Vertical Aim", true));
	public final BooleanSetting focus = add(new BooleanSetting("Focus Attacker", true));
	public final NumberSetting focusDistance = add(new NumberSetting("Focus Distance", 5.4, 1.0, 10.0, 0.1), focus::get);
	public final BooleanSetting onlyWhileAttack = add(new BooleanSetting("Only While Attack", false));
	public final BooleanSetting onlyWeapon = add(new BooleanSetting("Only Weapon", false));
	public final BooleanSetting mouseBlock = add(new BooleanSetting("Mouse Block", false));
	public final BooleanSetting throughBlocks = add(new BooleanSetting("Through Blocks", false));
	public final BooleanSetting halfBlocks = add(new BooleanSetting("Half Blocks", true), () -> !throughBlocks.get());
	public final BooleanSetting inGui = add(new BooleanSetting("In GUI", false));
	public final NumberSetting tuneSpeed = add(new NumberSetting("Tune Speed", 1.0, 0.1, 5.0, 0.05));
	public final NumberSetting tuneMagnet = add(new NumberSetting("Tune Magnet", 1.0, 0.0, 5.0, 0.05));
	public final NumberSetting tuneYield = add(new NumberSetting("Tune Yield", 1.0, 0.1, 10.0, 0.05));
	public final NumberSetting tuneFollow = add(new NumberSetting("Tune Follow", 1.0, 0.0, 1.5, 0.05));

	public static boolean blockUser = false;

	private static boolean rendererHooked = false;
	private static float partial = 1.0f;
	private static long lastNanos = 0L;
	private static long lastSeen = 0L;
	private static int targetId = -1;
	private static int focusId = -1;
	private static double pvYaw;
	private static double pvPitch;
	private static double twYaw;
	private static double twPitch;
	private static double lastAbsYaw;
	private static double lastAbsPitch;
	private static boolean haveAbs;
	private static double yieldF;
	private static double userAway;
	private static float lastYaw;
	private static float lastPitch;
	private static boolean haveLast;

	public AimAssistModule() {
		super("AimAssist", "Smoothly pulls your aim towards nearby targets", Category.COMBAT);
	}

	public static AimAssistModule instance() {
		return ModuleManager.get(AimAssistModule.class);
	}

	@Override
	protected void onDisable() {
		blockUser = false;
		dropTarget();
		focusId = -1;
		haveLast = false;
	}

	public static void frameFromRenderer(float partialTick) {
		rendererHooked = true;
		partial = partialTick;
		run();
	}

	public static void frameFromTick() {
		if (rendererHooked) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		run();
	}

	public static void onDamage(ClientboundDamageEventPacket pk) {
		AimAssistModule mod = instance();
		if (mod == null || !mod.enabled) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || pk.entityId() != mc.player.getId()) {
			return;
		}
		Entity src = pk.getSource(mc.level).getEntity();
		if (src != null && src != mc.player) {
			focusId = src.getId();
		}
	}

	private static void dropTarget() {
		targetId = -1;
		pvPitch = 0.0;
		pvYaw = 0.0;
		twPitch = 0.0;
		twYaw = 0.0;
		haveAbs = false;
		yieldF = 0.0;
		userAway = 0.0;
	}

	private static void run() {
		blockUser = false;
		AimAssistModule m = instance();
		if (m == null || !m.enabled) {
			return;
		}
		m.step();
	}

	private boolean wind() {
		return mode.is("Wind");
	}

	private double speedMax() {
		return wind() ? 20.0 : 92.0;
	}

	private double sYaw() {
		return Math.min(speedMax(), speedYaw.get());
	}

	private double sPitch() {
		return Math.min(speedMax(), speedPitch.get());
	}

	private void step() {
		Minecraft mc = Minecraft.getInstance();
		long now = System.nanoTime();
		double dt = lastNanos == 0L ? 0.0 : (now - lastNanos) / 1.0E9;
		lastNanos = now;
		LocalPlayer p = mc.player;
		if (p == null || mc.level == null) {
			dropTarget();
			focusId = -1;
			haveLast = false;
			return;
		}
		if (dt <= 0.0) {
			return;
		}
		dt = Math.min(dt, 0.05);

		boolean screenOk = mc.screen == null || (inGui.get() && !(mc.screen instanceof ClickGuiScreen));
		boolean active = screenOk
			&& !(onlyWhileAttack.get() && !mc.options.keyAttack.isDown())
			&& !(onlyWeapon.get() && !holdingWeapon(p));

		Entity target = null;
		Vec3 point = null;
		if (active) {
			target = pickTarget(mc, p, now);
			if (target != null) {
				point = trackPoint(mc, p, target, now);
				if (point == null) {
					target = null;
				}
			}
		}
		if (target == null) {
			dropTarget();
			lastYaw = p.getYRot();
			lastPitch = p.getXRot();
			haveLast = true;
			return;
		}
		if (target.getId() != targetId) {
			pvPitch = 0.0;
			pvYaw = 0.0;
			twPitch = 0.0;
			twYaw = 0.0;
			haveAbs = false;
			yieldF = 0.0;
			userAway = 0.0;
		}
		targetId = target.getId();
		blockUser = mouseBlock.get();

		boolean wind = wind();
		double rateMul = RATE_PER_SPEED * tuneSpeed.get() * (wind ? WIND_RATE : 1.0);

		double[] ca = absAngles(eye(p), box(target).getCenter());
		if (haveAbs && dt > 1.0E-4) {
			double ty = Mth.wrapDegrees(ca[0] - lastAbsYaw) / dt;
			double tp = (ca[1] - lastAbsPitch) / dt;
			ty = Mth.clamp(ty, -FOLLOW_MAX_VEL, FOLLOW_MAX_VEL);
			tp = Mth.clamp(tp, -FOLLOW_MAX_VEL, FOLLOW_MAX_VEL);
			double a = 1.0 - Math.exp(-dt / FOLLOW_SMOOTH);
			twYaw += (ty - twYaw) * a;
			twPitch += (tp - twPitch) * a;
		}
		lastAbsYaw = ca[0];
		lastAbsPitch = ca[1];
		haveAbs = true;

		double pred = prediction.get();
		if (pred > 0.01) {
			Vec3 v = new Vec3(target.getX() - target.xOld, target.getY() - target.yOld, target.getZ() - target.zOld);
			point = point.add(v.scale(pred));
		}

		double[] err = angleError(p, point);
		double ey0 = err[0];
		double ep0 = verticalAim.get() ? err[1] : 0.0;
		double ey = ey0;
		double ep = ep0;
		if (pred > 0.01) {
			double t = now / 1.0E9;
			double ph = targetId * 1.7;
			double amp = 0.4 * pred;
			ey += amp * (Math.sin(t * 7.3 + ph) + 0.5 * Math.sin(t * 13.1 + ph * 2.0)) / 1.5;
			if (verticalAim.get()) {
				ep += amp * 0.6 * (Math.sin(t * 6.1 + ph * 3.0) + 0.5 * Math.sin(t * 11.7 + ph)) / 1.5;
			}
		}

		double uy = haveLast ? Mth.wrapDegrees(p.getYRot() - lastYaw) : 0.0;
		double up = haveLast ? p.getXRot() - lastPitch : 0.0;
		double mag0 = Math.hypot(ey0, ep0);
		double away = 0.0;
		if (mag0 > 0.3) {
			away = Math.max(0.0, -(uy * ey0 + up * ep0) / mag0) / dt;
		}
		userAway += (away - userAway) * (1.0 - Math.exp(-dt / YIELD_SMOOTH));
		double rawYield = smooth(userAway * tuneYield.get() / YIELD_V0);
		double tauY = rawYield > yieldF ? YIELD_ATTACK : YIELD_RELEASE;
		yieldF += (rawYield - yieldF) * (1.0 - Math.exp(-dt / tauY));
		double yieldScale = 1.0 - YIELD_MAX * yieldF;

		double mag = 1.0 + MAGNET * tuneMagnet.get() * Math.exp(-mag0 / MAGNET_ZONE);
		double fovF = fovFactor(mag0);
		double pullScale = fovF * yieldScale;
		double stick = 1.0 - smooth((mag0 - STICK_FULL) / STICK_BAND);
		double followScale = fovF * stick * yieldScale;

		double sy = sYaw();
		double sp = sPitch();
		double dY = axis(ey, sy, rateMul * mag, pullScale, pvYaw, wind, dt, twYaw * follow(sy) * followScale, true);
		double dP = verticalAim.get()
			? axis(ep, sp, rateMul * mag, pullScale, pvPitch, wind, dt, twPitch * follow(sp) * followScale, false)
			: 0.0;
		apply(p, dY, dP);
		if (Math.abs(p.getXRot()) >= 89.99f) {
			pvPitch = 0.0;
		}
		lastYaw = p.getYRot();
		lastPitch = p.getXRot();
		haveLast = true;
	}

	private double follow(double speed) {
		double s = wind() ? speed * WIND_RATE : speed;
		return Mth.clamp(FOLLOW_BASE + s * FOLLOW_PER_SPEED, 0.0, 1.0) * tuneFollow.get();
	}

	private static double axis(double e, double speed, double rateMul, double pullScale, double pv, boolean wind, double dt, double followVel, boolean yawAxis) {
		double lambda = Math.max(0.05, speed * rateMul) * pullScale;
		double vcap = VCAP_BASE + VCAP_PER_SPEED * speed;
		double lim = lambda > 1.0E-6 ? vcap / lambda * Math.tanh(e * lambda / vcap) : 0.0;
		double want = lim * (1.0 - Math.exp(-lambda * dt)) / dt;
		double tau = Math.min(TAU_MAX, (wind ? TAU_K_WIND : TAU_K_SIMPLE) / Math.max(lambda, 0.001));
		pv += (want - pv) * (1.0 - Math.exp(-dt / tau));
		if (yawAxis) {
			pvYaw = pv;
		} else {
			pvPitch = pv;
		}
		double v = pv + followVel;
		if (wind) {
			double t = System.nanoTime() / 1.0E9;
			double ph = yawAxis ? 0.0 : 2.1;
			double w = (Math.sin(t * 5.3 + ph) + 0.5 * Math.sin(t * 9.7 + ph * 1.7)) / 1.5;
			v += 0.12 * Math.abs(pv) * w * pullScale;
		}
		return v * dt;
	}

	private static void apply(LocalPlayer p, double dyaw, double dpitch) {
		float newYaw = p.getYRot() + (float) dyaw;
		float newPitch = Mth.clamp(p.getXRot() + (float) dpitch, -90.0f, 90.0f);
		float dY = newYaw - p.getYRot();
		float dP = newPitch - p.getXRot();
		p.setYRot(newYaw);
		p.setXRot(newPitch);
		p.yRotO += dY;
		p.xRotO += dP;
	}

	private static Vec3 eye(LocalPlayer p) {
		return p.getEyePosition(partial);
	}

	private static AABB box(Entity e) {
		return e.getBoundingBox().move(e.getPosition(partial).subtract(e.position()));
	}

	private static double smooth(double x) {
		x = Mth.clamp(x, 0.0, 1.0);
		return x * x * (3.0 - 2.0 * x);
	}

	private double fovFactor(double ang) {
		double h = Math.min(180.0, fov.get() / 2.0);
		double a0 = h * 0.9;
		if (ang <= a0) {
			return 1.0;
		}
		if (ang <= h) {
			return 1.0 - (1.0 - FOV_SOFT) * smooth((ang - a0) / (h - a0));
		}
		double t = (ang - h) / FOV_BAND;
		return t >= 1.0 ? 0.0 : FOV_SOFT * (1.0 - smooth(t));
	}

	public static boolean holdingWeapon(LocalPlayer p) {
		ItemStack s = p.getMainHandItem();
		return s.is(ItemTags.SWORDS) || s.is(ItemTags.AXES) || s.is(Items.MACE);
	}

	private static double[] absAngles(Vec3 from, Vec3 to) {
		double dx = to.x - from.x;
		double dy = to.y - from.y;
		double dz = to.z - from.z;
		return new double[] {
			Math.toDegrees(Math.atan2(dz, dx)) - 90.0,
			-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)))
		};
	}

	private static double[] angleError(LocalPlayer p, Vec3 point) {
		double[] a = absAngles(eye(p), point);
		return new double[] {Mth.wrapDegrees(a[0] - p.getYRot()), a[1] - p.getXRot()};
	}

	private boolean typeAllowed(Entity e) {
		if (e instanceof Player) {
			return targets.isSelected("Players");
		}
		EntityType<?> t = e.getType();
		if (t == EntityType.END_CRYSTAL) {
			return targets.isSelected("Crystals");
		}
		if (t == EntityType.VILLAGER || t == EntityType.WANDERING_TRADER) {
			return targets.isSelected("Villagers");
		}
		if (!(e instanceof LivingEntity)) {
			return false;
		}
		MobCategory c = t.getCategory();
		if (c == MobCategory.MONSTER) {
			return targets.isSelected("Mobs");
		}
		if (c == MobCategory.CREATURE) {
			return targets.isSelected("Animals");
		}
		return false;
	}

	private boolean filterOk(LocalPlayer p, Entity e) {
		return e != p && typeAllowed(e) && e.isAlive() && !e.isSpectator();
	}

	private Entity pickTarget(Minecraft mc, LocalPlayer p, long now) {
		Vec3 eye = eye(p);
		if (focus.get() && focusId >= 0) {
			Entity f = mc.level.getEntity(focusId);
			if (f == null || !f.isAlive()) {
				focusId = -1;
			} else {
				double md = focusDistance.get();
				if (filterOk(p, f) && box(f).distanceToSqr(eye) <= md * md) {
					return f;
				}
			}
		}
		double halfFov = Math.min(180.0, fov.get() / 2.0);
		double rng = range.get();

		if (targetId >= 0) {
			Entity c = mc.level.getEntity(targetId);
			double r = rng * 1.1;
			if (c != null && filterOk(p, c) && box(c).distanceToSqr(eye) <= r * r) {
				Vec3 pt = trackPoint(mc, p, c, now);
				if (pt != null) {
					double[] err = angleError(p, pt);
					if (Math.hypot(err[0], err[1]) <= Math.min(180.0, halfFov + 45.0)) {
						return c;
					}
				}
			}
		}

		AABB search = p.getBoundingBox().inflate(rng + 1.0);
		List<Entity> list = mc.level.getEntities(p, search, e -> filterOk(p, e));
		Entity best = null;
		double bestScore = Double.MAX_VALUE;
		double rangeSq = rng * rng;
		for (Entity e : list) {
			double distSq = box(e).distanceToSqr(eye);
			if (distSq > rangeSq) {
				continue;
			}
			Vec3 pt = trackPoint(mc, p, e, now);
			if (pt == null) {
				continue;
			}
			double[] err = angleError(p, pt);
			double ang = Math.hypot(err[0], err[1]);
			if (ang > halfFov) {
				continue;
			}
			double score;
			if (priority.is("Distance")) {
				score = distSq;
			} else if (priority.is("Health")) {
				score = e instanceof LivingEntity le ? le.getHealth() : 1000.0;
			} else {
				score = ang;
			}
			if (score < bestScore) {
				bestScore = score;
				best = e;
			}
		}
		return best;
	}

	private Vec3 basePoint(LocalPlayer p, Entity e) {
		AABB b = box(e);
		Vec3 center = b.getCenter();
		if (aimPos.is("Center")) {
			return center;
		}
		Vec3 eye = eye(p);
		Vec3 look = p.getLookAngle();
		double m = Math.min(0.1, Math.min(b.getXsize(), Math.min(b.getYsize(), b.getZsize())) * 0.25);
		AABB in = b.deflate(m);
		Optional<Vec3> hit = in.clip(eye, eye.add(look.scale(range.get() + 3.0)));
		Vec3 pt;
		if (hit.isPresent()) {
			pt = hit.get();
		} else {
			double t = Math.max(0.0, center.subtract(eye).dot(look));
			Vec3 ray = eye.add(look.scale(t));
			pt = new Vec3(
				Mth.clamp(ray.x, in.minX, in.maxX),
				Mth.clamp(ray.y, in.minY, in.maxY),
				Mth.clamp(ray.z, in.minZ, in.maxZ));
		}
		return pt.add(center.subtract(pt).scale(0.3));
	}

	private Vec3 trackPoint(Minecraft mc, LocalPlayer p, Entity e, long now) {
		Vec3 base = basePoint(p, e);
		boolean cur = e.getId() == targetId;
		if (throughBlocks.get() || visible(mc, p, base)) {
			if (cur) {
				lastSeen = now;
			}
			return base;
		}
		if (cur && now - lastSeen < GRACE_NANOS) {
			return base;
		}
		return null;
	}

	private boolean visible(Minecraft mc, LocalPlayer p, Vec3 pt) {
		Vec3 from = eye(p);
		for (int i = 0; i < 6; i++) {
			BlockHitResult hit = mc.level.clip(new ClipContext(from, pt, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
			if (hit.getType() == HitResult.Type.MISS) {
				return true;
			}
			if (!halfBlocks.get()) {
				return false;
			}
			BlockPos pos = hit.getBlockPos();
			BlockState st = mc.level.getBlockState(pos);
			VoxelShape sh = st.getCollisionShape(mc.level, pos);
			if (!sh.isEmpty() && sh.max(Direction.Axis.Y) - sh.min(Direction.Axis.Y) > 0.5) {
				return false;
			}
			Vec3 dir = pt.subtract(hit.getLocation());
			if (dir.lengthSqr() < 1.0E-6) {
				return true;
			}
			from = hit.getLocation().add(dir.normalize().scale(0.05));
		}
		return false;
	}
}
