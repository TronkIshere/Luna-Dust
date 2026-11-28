shader_type canvas_item;

uniform bool reduced_motion;
varying vec4 tint;

void vertex() {
	tint = COLOR;
}

void fragment() {
	float drift = reduced_motion ? 0.0 : floor(TIME * 1.6);
	COLOR = texture(TEXTURE, UV + vec2(drift * TEXTURE_PIXEL_SIZE.x, 0.0)) * tint;
}
