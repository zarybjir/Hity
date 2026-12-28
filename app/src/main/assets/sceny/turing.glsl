// Živý vzor: skvrny a pruhy jako na zebře samy rostou, basy je ženou ven a údery sázejí nové.
vec3 paint(vec2 p) { float n = noise(p * 1.1 + uSeed), m = noise(p * .9 + 7. + uSeed); return n < .38 ? mix(uA, uC, smoothstep(.33, .38, n)) : mix(uC, uD, smoothstep(.55, .62, m)); }
float cellv(vec2 p) { vec3 x = paint(p) - uBase; return clamp(dot(prev(p) - uBase, x) / max(dot(x, x), .01), 0., 1.); }
vec3 scene(vec2 p, vec2 uv) {
  float f = min(uDt * 60., 2.), r = length(p); vec2 q = p * (1. - (.0004 + .0055 * uBlow.x + .0008 * uPart.x * uDrive) * f); q *= rot(.0009 * sin(uMove * .11) * f); float sz = .0085 * (1. + .55 * sin(p.x * 1.3 + uMove * .1) + .35 * (soft(clamp(abs(p.x) / wide(), .02, .95)) - .4) * .5), a = 0., b = 0., s = cellv(q);
  for (int i = 0; i < 7; i++) { float t = float(i) / 7. * 2. * PI + .3; vec2 d = vec2(cos(t), sin(t)); a += cellv(q + d * sz); b += cellv(q + d * sz * 2.35); } a /= 7.; b /= 7.; s = mix(s, a, .35); s += (a - b) * 1.15 * f + (s - .5) * .09 * f + (.5 - b) * .06; 
  for (int i = 0; i < 8; i++) { vec4 h = uHits[i]; if (h.x > .2) continue; vec2 at = vec2((hash(h.z) * 2. - 1.) * wide(), (hash(h.z + 3.) - .5) * 1.6 * tall()); float d = length(p - at); s = mix(s, .5 + .5 * sin(d * 90. - h.z), smoothstep(.02, 0., d - .05 - .55 * h.y * h.x)); }
  if (uTime < .4) s = noise(p * 22. + uSeed); s += (hash(p + fract(uTime)) - .5) * .008; return mix(uBase, paint(p), clamp(s, 0., 1.));
}
