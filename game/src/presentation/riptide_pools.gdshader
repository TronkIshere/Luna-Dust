shader_type canvas_item;

// The shape is sampled in map space and shared by adjacent tiles.
// Only reflected light moves. The shoreline and the depth mask stay fixed.
uniform sampler2D sea : source_color, filter_nearest, repeat_enable;
uniform sampler2D paving : source_color, filter_nearest, repeat_disable;
uniform vec2 floor_origin;
uniform vec2 flow;
uniform bool still;

void fragment() {
	vec2 grid = vec2(textureSize(TEXTURE, 0));
	vec2 p = floor(UV * grid * 32.0) * 0.5;
	vec3 levels = texture(TEXTURE, (p+0.25) / (grid*16.0)).rgb;
	float level = max(levels.r - 0.18*levels.b,levels.g) + 0.60*min(levels.r,levels.g);
	if (level < 0.14) {
		discard;
	}
	vec3 surf = texture(sea, (p+flow)/vec2(196.0,138.0)).rgb;
	vec3 wave = texture(sea, (p+flow.yx)/vec2(104.0,61.0)).rgb;
	// Long rock fissures deflect the shore. Fine ripples break up its lip.
	float stone = texture(sea, (p.yx+flow)/vec2(269.0,184.0)).g;
	vec2 bed_pos = mod(p*2.0 + floor_origin,vec2(736.0,256.0));
	vec3 bed = texture(paving,(bed_pos+vec2(0.5,256.5))/vec2(textureSize(paving,0))).rgb;
	float crevice = clamp((0.18-bed.r)*1.63,-0.19,0.20);
	float ripple = clamp((surf.g-0.115)*0.74+(stone-0.115)*1.44+crevice,-0.23,0.26);
	float fill = level + ripple;
	float deep = smoothstep(0.28,0.66,levels.g+ripple*0.48);
	float time = still ? 0.0 : floor(TIME*6.0)/6.0;
	float tilt = sin(floor(p.y*1.4)*3.17 + floor(p.x/5.0)*0.39 + time*1.8);
	float glint = smoothstep(0.183,0.247,wave.g+tilt*0.014);
	float edge = smoothstep(0.32,0.61,fill);
	float rim = smoothstep(0.423,0.454,fill)*(1.0-smoothstep(0.47,0.505,fill));
	float shallows = smoothstep(0.38,0.86,fill);
	vec3 pool = mix(vec3(0.062,0.156,0.151),vec3(0.024,0.224,0.232),shallows);
	pool += surf * vec3(0.18,0.44,0.49);
	pool = mix(pool,vec3(0.018,0.055,0.073)+surf*vec3(0.24,0.61,0.66),deep);
	pool += vec3(0.19,0.32,0.31)*glint*(0.78-0.36*deep);
	float caustic = smoothstep(0.133,0.168,surf.g)*smoothstep(0.08,0.15,stone);
	pool += vec3(0.028,0.084,0.086)*caustic*(0.8+0.20*tilt);
	pool *= mix(0.52,1.0,edge);
	pool += rim * vec3(0.22,0.34,0.32)*smoothstep(0.060,0.170,wave.g);
	float opacity = mix(0.36+0.33*edge,0.95,deep) * smoothstep(0.16,0.43,fill);
	COLOR = vec4(pool,opacity);
}
