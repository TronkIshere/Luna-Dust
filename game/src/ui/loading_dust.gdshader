shader_type canvas_item;
render_mode unshaded;

uniform float fill_y = 1.0;
uniform float grain_time = 0.0;
uniform float stream_on = 0.0;

void fragment() {
	float cavity = texture(TEXTURE, UV).a;
	vec2 px = floor(UV / TEXTURE_PIXEL_SIZE);
	float settled = step(fill_y, UV.y);
	float speck = float(mod(px.x * 13.0 + px.y * 7.0, 17.0) < 2.0);
	vec3 dust = mix(vec3(40.0, 72.0, 72.0), vec3(94.0, 143.0, 140.0), speck) / 255.0;
	float edge = settled * (1.0 - step(fill_y + TEXTURE_PIXEL_SIZE.y, UV.y));
	dust = mix(dust, vec3(94.0, 143.0, 140.0) / 255.0, edge);
	float grain = 0.0;
	for (int i = 0; i < 3; i++) {
		float x = floor((0.56 + float(i) * 0.04) / TEXTURE_PIXEL_SIZE.x);
		float y = floor(mod(grain_time * (24.0 + float(i) * 7.0) + float(i) * 6.0, 29.0));
		grain = max(grain, float(abs(px.x - x) < 0.5 && abs(px.y - y) < 0.5));
	}
	float falling = grain * stream_on * (1.0 - settled);
	COLOR = vec4(mix(dust, vec3(143.0, 199.0, 196.0) / 255.0, falling), cavity * max(settled, falling));
}
