package asura.client.render.sdf;

public record CornerRadii(float topLeft, float topRight, float bottomRight, float bottomLeft) {
	public static CornerRadii all(float radius) {
		return new CornerRadii(radius, radius, radius, radius);
	}
}
