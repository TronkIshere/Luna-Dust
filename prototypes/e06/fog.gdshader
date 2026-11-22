// E-06 fog: drifting value-noise fog, posterized into bands so it stays pixel-art.
shader_type canvas_item;

uniform vec4 fog_color : source_color = vec4(0.55, 0.60, 0.72, 1.0);
uniform float density = 0.2;
uniform vec2 room_tiles = vec2(52.0, 30.0);

float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }

float noise(vec2 p) {
	vec2 i = floor(p);
	vec2 f = fract(p);
	vec2 u = f * f * (3.0 - 2.0 * f);
	return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x),
			mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}

float fbm(vec2 p) {
	float v = 0.0;
	float a = 0.5;
	for (int i = 0; i < 4; i++) {
		v += a * noise(p);
		p *= 2.03;
		a *= 0.5;
	}
	return v;
}

void fragment() {
	vec2 p = UV * room_tiles * 0.25;
	float n = 0.6 * fbm(p + vec2(TIME * 0.12, TIME * 0.04)) + 0.4 * fbm(p * 0.5 - vec2(TIME * 0.05, 0.0));
	n = floor(n * 6.0) / 6.0;
	COLOR = vec4(fog_color.rgb, clamp(n * density * 2.0, 0.0, density * 1.5));
}
