shader_type canvas_item;
render_mode unshaded;

uniform vec2 silhouette_height;
varying float distance_from_feet;

void vertex() {
	distance_from_feet = (silhouette_height.x - VERTEX.y) / silhouette_height.y;
}

void fragment() {
	float fade = mix(1.0, 0.24, smoothstep(0.15, 1.0, distance_from_feet));
	COLOR = vec4(0.0, 0.0, 0.0, COLOR.a * 0.62 * fade);
}
