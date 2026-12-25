package asura.client.render.sky;

public final class SolarState {
	private static final Keyframe[] KEYFRAMES = {
		new Keyframe(0.0f, 0.86f, 1.14f, 0.6f, 0.68f, 0.92f, 0.38f),
		new Keyframe(3.0f, 0.85f, 1.15f, 0.58f, 0.66f, 0.92f, 0.36f),
		new Keyframe(4.4f, 0.86f, 1.12f, 0.66f, 0.7f, 0.9f, 0.42f),
		new Keyframe(5.4f, 0.9f, 1.02f, 0.78f, 0.78f, 0.9f, 0.6f),
		new Keyframe(6.2f, 0.94f, 0.88f, 1.26f, 0.66f, 0.42f, 1.5f),
		new Keyframe(7.4f, 1.0f, 0.9f, 1.18f, 0.84f, 0.58f, 1.35f),
		new Keyframe(9.6f, 1.0f, 0.95f, 1.08f, 0.92f, 0.74f, 1.14f),
		new Keyframe(12.0f, 1.0f, 1.0f, 1.0f, 0.97f, 0.86f, 1.0f),
		new Keyframe(14.4f, 1.0f, 0.98f, 1.02f, 0.95f, 0.82f, 1.05f),
		new Keyframe(16.4f, 0.99f, 0.92f, 1.14f, 0.87f, 0.64f, 1.22f),
		new Keyframe(17.4f, 0.96f, 0.86f, 1.3f, 0.74f, 0.46f, 1.55f),
		new Keyframe(18.2f, 0.9f, 0.92f, 0.84f, 0.78f, 0.88f, 0.7f),
		new Keyframe(19.4f, 0.88f, 1.04f, 0.72f, 0.74f, 0.92f, 0.58f),
		new Keyframe(20.6f, 0.87f, 1.1f, 0.66f, 0.7f, 0.92f, 0.48f),
		new Keyframe(22.0f, 0.87f, 1.12f, 0.64f, 0.7f, 0.92f, 0.44f)
	};

	public final float hours;
	public final float[] sunDir;
	public final float[] glowDir;
	public final float glowFocus;
	public final float sunVisibility;
	public final float[] sunColor;
	public final float sunGlareMult;

	private SolarState(float hours, float[] sunDir, float[] glowDir, float glowFocus, float sunVisibility, float[] sunColor, float sunGlareMult) {
		this.hours = hours;
		this.sunDir = sunDir;
		this.glowDir = glowDir;
		this.glowFocus = glowFocus;
		this.sunVisibility = sunVisibility;
		this.sunColor = sunColor;
		this.sunGlareMult = sunGlareMult;
	}

	public static SolarState evaluate(float rawHours) {
		float hours = wrapHours(rawHours);
		Keyframe kf = sample(hours);

		float angle = (hours - 6.0f) / 24.0f * (float) (Math.PI * 2.0);
		float sin = (float) Math.sin(angle);
		float cos = (float) Math.cos(angle);
		float tiltCos = (float) Math.cos(0.55f);
		float tiltSin = (float) Math.sin(0.55f);

		float[] rawDir = new float[]{cos, sin * tiltCos, sin * tiltSin};
		boolean night = rawDir[1] < 0.0f;
		float[] sunDir = night ? new float[]{-rawDir[0], -rawDir[1], -rawDir[2]} : rawDir.clone();

		float sunVis = Math.clamp(sunDir[1] / 0.06f, 0.0f, 1.0f);
		sunVis = sunVis * sunVis * (3.0f - 2.0f * sunVis);

		float glow = Math.clamp((rawDir[1] + 0.38f) / 0.32f, 0.0f, 1.0f);
		glow = glow * glow * (3.0f - 2.0f * glow);

		return new SolarState(
			hours,
			sunDir,
			rawDir,
			glow,
			sunVis,
			new float[]{kf.sunR, kf.sunG, kf.sunB},
			kf.glareMult
		);
	}

	public static float wrapHours(float hours) {
		float wrapped = hours % 24.0f;
		return wrapped < 0.0f ? wrapped + 24.0f : wrapped;
	}

	private static Keyframe sample(float hours) {
		int idx = 0;
		while (idx < KEYFRAMES.length && KEYFRAMES[idx].hour <= hours) {
			idx++;
		}
		Keyframe prev = KEYFRAMES[(idx - 1 + KEYFRAMES.length) % KEYFRAMES.length];
		Keyframe next = KEYFRAMES[idx % KEYFRAMES.length];
		float span = hourDiff(prev.hour, next.hour);
		float t = span <= 0.0f ? 0.0f : Math.clamp(hourDiff(prev.hour, hours) / span, 0.0f, 1.0f);
		t = t * t * (3.0f - 2.0f * t);
		return new Keyframe(
			hours,
			lerp(prev.tintG, next.tintG, t),
			lerp(prev.tintB, next.tintB, t),
			lerp(prev.sunR, next.sunR, t),
			lerp(prev.sunG, next.sunG, t),
			lerp(prev.sunB, next.sunB, t),
			lerp(prev.glareMult, next.glareMult, t)
		);
	}

	private static float hourDiff(float a, float b) {
		float d = b - a;
		return d <= 0.0f ? d + 24.0f : d;
	}

	private static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}

	private record Keyframe(float hour, float tintG, float tintB, float sunR, float sunG, float sunB, float glareMult) {
	}
}
