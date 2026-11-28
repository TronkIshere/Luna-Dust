shader_type canvas_item;
render_mode unshaded;
uniform float strength = 0.0;
uniform float darkening = 0.48;
void fragment() {
	vec2 distance_from_focus = (UV - vec2(0.5, 0.54)) * vec2(1.0, 0.82);
	float edge = smoothstep(0.18, 0.62, length(distance_from_focus));
	float floor_blend = 1.0 - smoothstep(0.88, 1.0, UV.y);
	COLOR = vec4(0.028, 0.033, 0.043, (darkening + edge * 0.26) * floor_blend * strength);
}
