shader_type canvas_item;

uniform vec2 contour[32];
uniform int vertex_count;
uniform float width_px;
varying vec2 map_position;

void vertex() {
	map_position = VERTEX;
}

void fragment() {
	float distance_squared = width_px * width_px;
	vec2 a = contour[vertex_count - 1];
	for (int i = 0; i < vertex_count; i++) {
		vec2 b = contour[i];
		vec2 segment = b - a;
		vec2 at = map_position - a;
		vec2 nearest = at - segment * clamp(dot(at, segment) / max(1.0, dot(segment, segment)), 0.0, 1.0);
		distance_squared = min(distance_squared, dot(nearest, nearest));
		a = b;
	}
	COLOR.a *= smoothstep(0.0, width_px, sqrt(distance_squared));
}
