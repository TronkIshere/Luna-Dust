shader_type canvas_item;

// Animate reflected light only on the turquoise mineral and water pixels.
// Quantise to the art grid. Walls, the waterline and all silhouettes stay put.
varying vec2 world;

void vertex() {
	world = VERTEX;
}

void fragment() {
	float wet = smoothstep(0.045, 0.135, min(COLOR.g, COLOR.b) - COLOR.r);
	vec2 shelf = floor(world * vec2(0.32, 1.5));
	float t = floor(TIME * 6.0) / 6.0;
	float glint = sin(shelf.y * 3.7 + shelf.x * 0.35 + t * 2.1);
	glint *= sin(shelf.y * 1.83 - shelf.x * 0.21 - t * 1.6);
	COLOR.rgb *= 1.0 + wet * (0.08 + glint * 0.43);
}
