shader_type canvas_item;

uniform float flame : hint_range(0.0, 1.0) = 1.0;

void fragment() {
	// The bright yellow pixels belong to the flame. Keep the iron frame legible.
	float glass = smoothstep(0.47, 0.70, COLOR.g) * smoothstep(0.03, 0.12, COLOR.r - COLOR.b);
	vec3 extinguished = COLOR.rgb * vec3(0.32, 0.34, 0.42);
	COLOR.rgb = mix(COLOR.rgb, extinguished, glass * (1.0 - flame));
}
