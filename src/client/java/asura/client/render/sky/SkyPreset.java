package asura.client.render.sky;

public enum SkyPreset {
	STORM("Storm", new Keyframe[]{
		new Keyframe(0.0f, rgb(0.022f, 0.028f, 0.036f), rgb(0.052f, 0.06f, 0.07f), rgb(0.016f, 0.02f, 0.026f), rgb(0.115f, 0.13f, 0.15f), rgb(0.026f, 0.032f, 0.04f), 0.97f, 0.9f, 1.55f, 0.036f, 0.44f, rgb(0.06f, 0.068f, 0.08f), 0.0f, 0.05f),
		new Keyframe(4.8f, rgb(0.048f, 0.055f, 0.066f), rgb(0.105f, 0.11f, 0.125f), rgb(0.03f, 0.035f, 0.042f), rgb(0.2f, 0.215f, 0.24f), rgb(0.05f, 0.058f, 0.07f), 0.96f, 0.88f, 1.55f, 0.036f, 0.48f, rgb(0.115f, 0.12f, 0.135f), 0.0f, 0.06f),
		new Keyframe(6.3f, rgb(0.085f, 0.092f, 0.105f), rgb(0.25f, 0.195f, 0.175f), rgb(0.05f, 0.055f, 0.065f), rgb(0.34f, 0.315f, 0.315f), rgb(0.08f, 0.085f, 0.098f), 0.97f, 0.86f, 1.55f, 0.038f, 0.56f, rgb(0.245f, 0.205f, 0.19f), 0.0f, 0.08f),
		new Keyframe(8.0f, rgb(0.135f, 0.155f, 0.175f), rgb(0.265f, 0.29f, 0.31f), rgb(0.07f, 0.08f, 0.092f), rgb(0.45f, 0.48f, 0.51f), rgb(0.092f, 0.105f, 0.122f), 0.97f, 0.85f, 1.55f, 0.038f, 0.52f, rgb(0.265f, 0.29f, 0.312f), 0.0f, 0.1f),
		new Keyframe(12.0f, rgb(0.16f, 0.185f, 0.205f), rgb(0.31f, 0.34f, 0.36f), rgb(0.082f, 0.094f, 0.108f), rgb(0.51f, 0.545f, 0.575f), rgb(0.1f, 0.115f, 0.135f), 0.98f, 0.85f, 1.6f, 0.04f, 0.55f, rgb(0.305f, 0.335f, 0.358f), 0.0f, 0.1f),
		new Keyframe(16.8f, rgb(0.14f, 0.158f, 0.176f), rgb(0.28f, 0.3f, 0.318f), rgb(0.072f, 0.082f, 0.095f), rgb(0.47f, 0.495f, 0.522f), rgb(0.094f, 0.107f, 0.125f), 0.97f, 0.86f, 1.55f, 0.039f, 0.54f, rgb(0.278f, 0.298f, 0.318f), 0.0f, 0.09f),
		new Keyframe(18.3f, rgb(0.082f, 0.088f, 0.1f), rgb(0.255f, 0.19f, 0.165f), rgb(0.048f, 0.053f, 0.062f), rgb(0.33f, 0.3f, 0.298f), rgb(0.078f, 0.082f, 0.094f), 0.97f, 0.87f, 1.55f, 0.038f, 0.58f, rgb(0.25f, 0.2f, 0.18f), 0.0f, 0.08f),
		new Keyframe(20.5f, rgb(0.04f, 0.046f, 0.056f), rgb(0.09f, 0.095f, 0.108f), rgb(0.026f, 0.03f, 0.037f), rgb(0.175f, 0.188f, 0.21f), rgb(0.042f, 0.049f, 0.06f), 0.97f, 0.89f, 1.55f, 0.037f, 0.46f, rgb(0.098f, 0.104f, 0.118f), 0.0f, 0.06f)
	});

	private final String displayName;
	private final Keyframe[] keyframes;

	SkyPreset(String displayName, Keyframe[] keyframes) {
		this.displayName = displayName;
		this.keyframes = keyframes;
	}

	public Keyframe sample(float hours) {
		float wrapped = SolarState.wrapHours(hours);
		int idx = 0;
		while (idx < keyframes.length && keyframes[idx].hour <= wrapped) {
			idx++;
		}
		Keyframe prev = keyframes[(idx - 1 + keyframes.length) % keyframes.length];
		Keyframe next = keyframes[idx % keyframes.length];
		float span = hourDiff(prev.hour, next.hour);
		float t = span <= 0.0f ? 0.0f : Math.clamp(hourDiff(prev.hour, wrapped) / span, 0.0f, 1.0f);
		t = t * t * (3.0f - 2.0f * t);
		return new Keyframe(
			wrapped,
			lerpRgb(prev.skyZenith, next.skyZenith, t),
			lerpRgb(prev.skyHorizon, next.skyHorizon, t),
			lerpRgb(prev.skyNadir, next.skyNadir, t),
			lerpRgb(prev.cloudLit, next.cloudLit, t),
			lerpRgb(prev.cloudShadow, next.cloudShadow, t),
			lerp(prev.cloudCover, next.cloudCover, t),
			lerp(prev.cloudDark, next.cloudDark, t),
			lerp(prev.cloudScale, next.cloudScale, t),
			lerp(prev.cloudSpeed, next.cloudSpeed, t),
			lerp(prev.hazeAmount, next.hazeAmount, t),
			lerpRgb(prev.hazeColor, next.hazeColor, t),
			lerp(prev.sunSize, next.sunSize, t),
			lerp(prev.sunGlare, next.sunGlare, t)
		);
	}

	private static float[] rgb(float r, float g, float b) {
		return new float[]{r, g, b};
	}

	private static float hourDiff(float a, float b) {
		float d = b - a;
		return d <= 0.0f ? d + 24.0f : d;
	}

	private static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}

	private static float[] lerpRgb(float[] a, float[] b, float t) {
		return new float[]{lerp(a[0], b[0], t), lerp(a[1], b[1], t), lerp(a[2], b[2], t)};
	}

	public record Keyframe(
		float hour,
		float[] skyZenith,
		float[] skyHorizon,
		float[] skyNadir,
		float[] cloudLit,
		float[] cloudShadow,
		float cloudCover,
		float cloudDark,
		float cloudScale,
		float cloudSpeed,
		float hazeAmount,
		float[] hazeColor,
		float sunSize,
		float sunGlare
	) {
	}
}
