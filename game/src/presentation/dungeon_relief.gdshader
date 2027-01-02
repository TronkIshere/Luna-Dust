shader_type canvas_item;

// One texel per cell. Red is solid, green exterior, blue first visible floor.
// Fetch the mask at integer coordinates, independently of the art UVs.
uniform sampler2D grid : filter_nearest, repeat_disable;
uniform sampler2D section : filter_nearest, repeat_disable;
uniform sampler2D coping : source_color, filter_nearest, repeat_enable;
uniform sampler2D brick : source_color, filter_nearest, repeat_enable;
uniform float drop;
uniform sampler2D rock : source_color, filter_nearest, repeat_disable;
uniform sampler2D entrance : source_color, filter_nearest, repeat_disable;
uniform sampler2D side_flight : source_color, filter_nearest, repeat_disable;
uniform sampler2D down_flight : source_color, filter_nearest, repeat_disable;
uniform vec2 west_mouth = vec2(-2048.0);
uniform vec2 east_mouth = vec2(-2048.0);
uniform vec2 south_mouth = vec2(-2048.0);
uniform vec4 gate;
uniform vec4 source;
uniform vec2 offset;
uniform float ledge;
uniform vec2 atlas_scale;
uniform float cell;
uniform float weathering;
uniform bool temple;
uniform vec2 anchor;

vec3 cell_at(ivec2 point, ivec2 size) {
	return texelFetch(grid, clamp(point, ivec2(0), size-ivec2(1)), 0).rgb;
}

// Each stair is an uninterrupted material inside the cut, with the head
// tangent to the landing. The western passage reflects only the lateral axis.
vec4 descent(vec2 pos) {
	vec2 s = pos-south_mouth-vec2(-18.0,5.0);
	if (s.x >= 0.0 && s.x < 36.0 && s.y >= 0.0 && s.y < 56.0) {
		vec3 flight = texture(down_flight,s/vec2(36.0,56.0)).rgb;
		float side = min(s.x,36.0-s.x);
		flight *= mix(0.46,0.89,smoothstep(0.0,2.5,side));
		flight *= mix(0.64,1.0,smoothstep(0.0,2.0,s.y));
		return vec4(flight,1.0-smoothstep(48.0,56.0,s.y));
	}
	vec2 lateral = (pos.x < west_mouth.x) ?
			(pos-west_mouth)*vec2(-1.0,1.0) : pos-east_mouth;
	vec2 q = lateral-vec2(8.0,-16.0);
	if (q.x >= 0.0 && q.x < 40.0 && q.y >= 0.0 && q.y < 40.0) {
		vec3 flight = texture(side_flight,q/vec2(40.0,40.0)).rgb;
		float shade = 0.70+0.39*smoothstep(0.0,10.0,q.x);
		float end = 1.0-smoothstep(28.0,39.0,q.x);
		shade *= mix(0.55,1.0,smoothstep(0.0,1.75,q.x));
		return vec4(flight*shade,end);
	}
	return vec4(0.0);
}

void fragment() {
	ivec2 size = textureSize(grid, 0);
	vec2 p = UV * vec2(size);
	ivec2 i = ivec2(floor(p));
	vec2 local = fract(p) * cell;
	vec4 profile = round(texelFetch(section,i,0)*255.0);
	vec3 here = cell_at(i, size);
	vec3 below = cell_at(i+ivec2(0,1), size);
	vec3 above = cell_at(i-ivec2(0,1), size);
	vec3 left = cell_at(i-ivec2(1,0), size);
	vec3 right = cell_at(i+ivec2(1,0), size);
	vec4 dist = vec4(local, cell-local);
	vec4 solid = vec4(left.r, above.r, right.r, below.r);
	vec2 pos = floor(p*cell*2.0)*0.5;
	vec2 opening = pos-gate.xy;
	vec4 arch = vec4(0.0);
	float jamb = 1.0;
	if (gate.z > 0.0 && opening.y >= 0.0 && opening.y < gate.w) {
		vec2 t = opening / gate.zw;
		if (t.x >= 0.0 && t.x < 1.0) {
			vec2 atlas = (source.xy + t * source.zw) / vec2(textureSize(entrance,0));
			arch = texture(entrance,atlas);
			// Remove the atlas backdrop above the crown, leaving the dark
			// interior of the passage intact below the keystone.
			if (t.y < 0.30 && max(max(arch.r,arch.g),arch.b) < 0.055) {
				arch.a = 0.0;
			}
			arch.rgb *= vec3(0.80,0.82,0.82) * mix(0.58,1.0,smoothstep(0.0,2.0,gate.w-opening.y));
		}
		float gap = max(-opening.x,opening.x-gate.z);
		jamb = mix(0.46,1.0,smoothstep(0.0,5.0,gap));
	}
	vec4 stair = descent(pos);
	if (stair.a > 0.0) {
		COLOR = stair;
	} else if (arch.a > 0.5) {
		COLOR = arch;
	} else if (here.g > 0.5) {
		// A continuous retaining wall extends down from the exposed floor,
		// behind the stairs. Each column starts at its own ledge height.
		if (profile.b < 0.5) {
			discard;
		}
		float depth = (profile.b-1.0)*cell+local.y;
		vec2 wall_uv = vec2(pos.x,depth);
		vec3 base = texture(brick, wall_uv/vec2(64.0,49.0)).rgb;
		vec2 face_uv = vec2(fract((pos.x+offset.x)*atlas_scale.x),
			ledge + (1.0-ledge)*min(0.998,depth/drop));
		vec3 stone = texture(rock,face_uv).rgb;
		vec3 wall = mix(stone,base,0.68*smoothstep(3.0,19.0,depth));
		vec3 wear = texture(coping,pos/vec2(59.0,51.0)).rgb;
		wall *= clamp(0.68+wear*2.3,vec3(0.48),vec3(1.23));
		float shade = 1.07-0.9*smoothstep(1.0,drop,depth);
		shade *= 0.82+0.18*smoothstep(0.0,3.0,depth);
		COLOR = vec4(wall*shade,1.0-smoothstep(drop*0.64,drop,depth));
	} else if (here.r < 0.5) {
		// Soft contact along a wall and a rounded falloff past its ends.
		vec4 reach = dist / vec4(8.0,12.0,5.0,5.0);
		vec4 sides = mix(vec4(2.0),reach,solid);
		float d = min(min(sides.x,sides.y),min(sides.z,sides.w));
		vec2 near = min(reach.xy, reach.zw);
		ivec2 corner = ivec2(mix(vec2(-1.0),vec2(1.0),step(reach.zw,reach.xy)));
		if (cell_at(i+corner,size).r > 0.5) {
			d = min(d,length(near));
		}
		COLOR = vec4(0.012,0.016,0.018,(1.0-smoothstep(0.0,1.0,d))*0.58);
	} else {
		vec2 uv = fract((pos+offset) * atlas_scale);
		vec3 cap = texture(rock, vec2(uv.x, uv.y*ledge)).rgb;
		// The anchor is unique to the broad central rock. On narrow returns
		// use the plain section of the very same slab instead of half a ring.
		if (temple && length((pos-anchor)*vec2(0.8,1.0)) > 37.0) {
			vec2 stone = vec2(uv.x - 0.30, uv.y*ledge);
			float mask = 1.0-smoothstep(0.115,0.20,abs(uv.x-0.50));
			cap = mix(cap,texture(rock,stone).rgb,mask);
		}
		float grain = clamp((cap.g-0.22)*7.5, -1.0, 1.0);
		vec4 rim = mix(dist, vec4(64.0), solid);
		float sides = min(rim.x,rim.z);
		float ends = min(rim.y,rim.w);
		float chip = (0.8-grain*0.7)*weathering;
		float edge = min(min(sides,ends), (sides+ends-3.0)*0.71)-chip;
		float height = profile.r;
		float foot = dist.w + profile.g;
		if (profile.a > 0.5) {
			// Worn ashlar cap around the entire rim. Wide interior islands
			// keep the original boss motif on their horizontal stone plane.
			vec2 tile = fract(pos/cell);
			float variant = mod(float(i.x*13+i.y*7+i.x*i.y*11),17.0);
			if (mod(variant,2.0) > 0.5) {
				tile.x = 1.0-tile.x;
			}
			vec4 patch = vec4(132.0,12.0,147.0,93.0);
			if (variant > 11.5) {
				patch = vec4(102.0,110.0,132.0,117.0);
			} else if (variant > 6.5) {
				patch = vec4(40.0,232.0,142.0,99.0);
			}
			vec3 blocks = texture(coping,(patch.xy+patch.zw*tile)/vec2(textureSize(coping,0))).rgb;
			cap = mix(blocks*1.50,cap,0.34);
			float seam = min(min(dist.x,dist.z),min(dist.y,dist.w));
			cap *= mix(0.61,1.0,smoothstep(0.0,1.2,seam));
		}
		float cut = foot-height-grain*weathering;
		if (edge < 0.0) {
			vec4 outside = vec4(left.g,above.g,right.g,below.g);
			if (dot(outside, 1.0-step(vec4(3.0), dist)) > 0.5) {
				COLOR = vec4(0.035,0.04,0.04,1.0);
			} else {
				// Paving extends underneath the chipped corners.
				COLOR = vec4(0.012,0.016,0.018,0.57);
			}
		} else {
			vec3 rgb;
			if (cut < 0.0 && height > 0.0) {
				float face = ledge + (1.0-ledge)*min(0.995, -cut/max(height,21.0));
				rgb = texture(rock, vec2(uv.x, face)).rgb;
				rgb *= mix(0.41, 1.05, smoothstep(0.0,5.5,foot));
				rgb *= mix(0.69,1.0,smoothstep(0.0,3.5,-cut));
			} else {
				rgb = cap * 1.09;
				// Cool worn edges catch the key light on the top plane.
				float lip = height > 0.0 ? min(cut,edge) : edge;
				rgb *= 1.0 + 0.41*(1.0-smoothstep(0.0,1.6,lip));
			}
			rgb *= mix(0.52,1.0,smoothstep(0.0,2.8,rim.z-chip));
			COLOR = vec4(rgb*jamb,1.0);
		}
	}
}
