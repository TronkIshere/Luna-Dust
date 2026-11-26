shader_type canvas_item;
render_mode unshaded;

uniform sampler2D bank : filter_nearest, repeat_disable;
uniform float elapsed = 0.0;
varying vec4 scene_tint;

void vertex() {
	scene_tint = COLOR;
}

float cloud_alpha(vec2 point, float width, float height, float y, float velocity, float offset) {
	float x = mod(point.x - elapsed * velocity + offset, 640.0 + width) - width;
	vec2 sample_at = vec2(x / width, (point.y - y) / height);
	if (sample_at.x < 0.0 || sample_at.x >= 1.0 || sample_at.y < 0.0 || sample_at.y >= 1.0) {
		return 0.0;
	}
	return texture(bank, sample_at).a;
}

void fragment() {
	float sky = texture(TEXTURE, UV).a;
	vec2 point = floor(UV * vec2(640.0, 272.0));
	float high_bank = cloud_alpha(point, 345.0, 46.0, -2.0, 2.1, 404.0);
	float low_bank = cloud_alpha(point, 386.0, 42.0, 14.0, 4.6, 110.0);
	float opacity = max(high_bank * 0.45, low_bank * 0.34);
	COLOR = vec4(vec3(0.19, 0.28, 0.29) * scene_tint.rgb, opacity * sky * scene_tint.a);
}
