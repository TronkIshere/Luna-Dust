shader_type canvas_item;
render_mode unshaded;

uniform vec2 chamber_size;
uniform vec2 lantern_position;
uniform float radius;
uniform float opacity;

void fragment() {
	vec2 pixel = floor(UV * chamber_size / 2.0) * 2.0;
	float distance_from_lantern = distance(pixel, lantern_position);
	float mist = smoothstep(radius * 0.65, radius * 1.35, distance_from_lantern);
	COLOR = vec4(0.035, 0.028, 0.066, mist * opacity);
}
