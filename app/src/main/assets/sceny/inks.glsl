// SVETLO
// Inkoust: skutečná kapalina. Každý úder vstříkne na papír barvu a proud ji rozvine do kouře.
vec3 scene(vec2 p, vec2 uv) {
  vec2 e = 3. / uRes; vec3 d = texture(uDye, uv).rgb; float a = dot(d, vec3(.33)), gx = dot(texture(uDye, uv + vec2(e.x, 0)).rgb, vec3(.33)) - a, gy = dot(texture(uDye, uv + vec2(0, e.y)).rgb, vec3(.33)) - a;
  vec3 c = uBase * uBase * (.97 + .03 * (fbm(p * 46.) - .5) + .02 * (noise(p * 210.) - .5)); vec3 n = normalize(vec3(-gx, -gy, .22)); float lit = dot(n, normalize(vec3(-.5, .7, .9))); c *= exp(-d * 1.05); c *= 1. + (lit - .73) * .5 * smoothstep(.05, .6, a); return c;
}
// TELO 900 inkoust
void spot(float i) { vec3 h = rnd(i + floor(uSeed * 100.)); float w = wide(); if (h.z < .3) return; at = vec2((h.x * 2. - 1.) * w, (h.y - .5) * 2. * tall()); vec3 d = textureLod(uDye, (at * min(uRes.x, uRes.y) + uCenter) / uRes, 4.).rgb; at += .02 * vec2(sin(uMove * .3 + h.z * 50.), cos(uMove * .23 + h.x * 40.)); float near = smoothstep(.01, .25, dot(d, vec3(.33))); size = (.0012 + .010 * pow(h.z, 9.)) * near * (.6 + .8 * band(h.x)); vec3 c = pick(floor(h.y * 40.)); light = mix(c * c, vec3(1), .12); soft_ = -1.; if (near < .3) at = vec2(9); }
// TOK .10 24.
#define PAINT(t) stain(t)
vec3 stain(float t) { vec3 c = pick(floor(t)); return min(-log(max(c * c, .012)), 3.4) * .62; } // co barva z bílého světla pohltí

vec4 jet(float k) { float t = uMove * .13 + k * 2.4 + uSeed; vec2 s = span() * .5; float up = mod(k, 2.) < .5 ? 1. : -1.; return vec4(s.x * (-.72 + .48 * k + .12 * sin(t * 1.3)), -up * (.34 + .06 * sin(t)), .9 * sin(t * 1.7 + k), up); }
vec2 blot(vec4 h) { return vec2((hash(h.z) * 2. - 1.) * span().x * .42, (hash(h.z + 3.) - .5) * .55); }
vec2 push(vec2 p) {
  vec2 f = vec2(0); for (int i = 0; i < 4; i++) { float k = float(i); vec4 j = jet(k); vec2 q = p - j.xy; float v = band(.06 + .2 * k); f += vec2(j.z, j.w) * (3. + 30. * v * v) * exp(-dot(q, q) * 420.); }
  for (int i = 0; i < 8; i++) { vec4 h = uHits[i]; if (h.x > .12) continue; vec2 q = p - blot(h); f += q * 420. * h.y * exp(-dot(q, q) * 110.); } return f + .3 * vec2(sin(p.y * 7. + uMove * .5), cos(p.x * 4. - uMove * .4)); }
vec4 pour(vec2 p) {
  vec3 c = vec3(0); for (int i = 0; i < 4; i++) { float k = float(i); vec4 j = jet(k); vec2 q = p - j.xy; float v = band(.06 + .2 * k); c += stain(k + floor(uSeed)) * exp(-dot(q, q) * 620.) * (1. + 34. * v * v); }
  for (int i = 0; i < 8; i++) { vec4 h = uHits[i]; if (h.x > .10) continue; vec2 q = p - blot(h); float r = length(q) * (1. + .7 * noise(normalize(q + 1e-4) * 4. + h.z)); c += stain(h.w + floor(h.z)) * smoothstep(.13, .06, r) * 46. * h.y; } return vec4(c - .035 - .25 * texture(uDye, uv0(p)).rgb * smoothstep(.35, .0, dot(texture(uDye, uv0(p)).rgb, vec3(.33))), 1.); }
