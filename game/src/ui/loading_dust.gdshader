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
	vec3 dark = vec3(0.10, 0.17, 0.17);
	vec3 dust = mix(vec3(0.23, 0.40, 0.39), vec3(0.42, 0.67, 0.63), speck);
	float grain = 0.0;
	for (int i = 0; i < 3; i++) {
		float x = floor((0.56 + float(i) * 0.04) / TEXTURE_PIXEL_SIZE.x);
		float y = floor(mod(grain_time * (20.0 + float(i) * 5.0) + float(i) * 6.0, 22.0));
		grain = max(grain, float(abs(px.x - x) < 0.5 && abs(px.y - y) < 0.5));
	}
	COLOR = vec4(mix(mix(dark, dust, settled), vec3(0.56, 0.78, 0.76),
		grain * stream_on * (1.0 - settled)), cavity);
}
