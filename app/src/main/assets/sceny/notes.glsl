// SVETLO
// Noty: tahy inkoustu se vlní kapalinou přes papír a odlétají z nich noty, každá na své pásmo.
float note(vec2 q, float kind) {
  vec2 h = (q - vec2(-.16, -.42)) * rot(.42); float d = length(h * vec2(1., 1.45)) - .235; d = min(d, seg(q, vec2(.05, -.36), vec2(.05, .52)) - .032);
  if (kind < 1.) { float x = q.x - .05, y = .52 - .42 * x - .75 * x * x; d = min(d, max(abs(q.y - y + .12 * x) - .085 * (1. - x * 1.6), max(-x, x - .42))); }
  else if (kind < 2.) { vec2 h2 = (q - vec2(.42, -.3)) * rot(.42); d = min(d, length(h2 * vec2(1., 1.45)) - .235); d = min(d, seg(q, vec2(.63, -.24), vec2(.63, .64)) - .032); d = min(d, seg(q, vec2(.05, .5), vec2(.63, .62)) - .07); }
  return d;
}
vec3 scene(vec2 p, vec2 uv) {
  float T = tall(), W = wide(); vec2 e = 3. / uRes; vec3 d = texture(uDye, uv).rgb; float a = dot(d, vec3(.33)), gx = dot(texture(uDye, uv + vec2(e.x, 0)).rgb, vec3(.33)) - a, gy = dot(texture(uDye, uv + vec2(0, e.y)).rgb, vec3(.33)) - a; vec3 c = uBase * uBase * (.97 + .03 * (fbm(p * 46.) - .5) + .02 * (noise(p * 210.) - .5)); vec3 n = normalize(vec3(-gx, -gy, .22)); c *= exp(-d * 1.05); c *= 1. + (dot(n, normalize(vec3(-.5, .7, .9))) - .73) * .5 * smoothstep(.05, .6, a);
  for (int i = 0; i < 18; i++) {
    float k = float(i), h = hash(k * 3.1 + uSeed), sp = .018 + .03 * h, l = fract(hash(k + 5.) + uMove * sp), b = .06 + .8 * hash(k + 11.), v = band(b); vec2 at = vec2((l * 2. - 1.) * W * 1.15, T * .82 * sin(l * 11. + k * 2.4) * (.55 + .45 * hash(k + 2.))); if (k > 8.) at.x = -at.x; float s = (.1 + .1 * hash(k + 7.)) * (.8 + .55 * v + .15 * uBlow.x); vec2 q = p - at; if (length(q) > s * 1.1) continue; q = q * rot(.5 * sin(uMove * .35 + k * 2.)) / s; float d = note(q, floor(h * 3.)) * s; vec3 col = pick(k + floor(k / 4.)); col *= col; c = mix(c, c * .7, .5 * smoothstep(.02, 0., note(q + vec2(-.06, .07), floor(h * 3.)) * s)); col = mix(col * .72, col * 1.1 + .06, smoothstep(-.6, .5, q.y)); c = mix(c, col, edge(d)); }
  return c;
}
// TOK .34 20.
#define PAINT(t) stain(t)
vec3 stain(float t) { vec3 c = pick(floor(t)); return min(-log(max(c * c, .012)), 3.4) * .62; } // co barva z bílého světla pohltí

float way(float x, float k) { return .24 * sin(x * (1.7 + .2 * k) + uMove * .22 + k * PI * .66 + uSeed) + .06 * sin(x * 4.1 - uMove * .31 + k); }
vec2 push(vec2 p) { vec2 f = vec2(0); for (int i = 0; i < 3; i++) { float k = float(i), y = way(p.x, k), v = trail(.08 + .3 * k, clamp(abs(p.x) * .2, 0., 1.)), d = p.y - y, s = (way(p.x + .02, k) - y) / .02; f += normalize(vec2(1., s)) * (k == 1. ? -1. : 1.) * (1.2 + 5. * v * v) * exp(-d * d * 300.); } for (int i = 0; i < 8; i++) { vec4 h = uHits[i]; if (h.x > .12) continue; float x = (hash(h.z) * 2. - 1.) * span().x * .42; vec2 q = p - vec2(x, way(x, h.w)); f += q * 420. * h.y * exp(-dot(q, q) * 90.); } return f; }
vec4 pour(vec2 p) { vec3 c = vec3(0); for (int i = 0; i < 3; i++) { float k = float(i), v = trail(.08 + .3 * k, clamp(abs(p.x) * .2, 0., 1.)), d = p.y - way(p.x, k), n = noise(vec2(p.x * 5. - uMove * .8, k * 9.)) * noise(vec2(p.x * 3. - uMove * .5, d * 60.)); c += stain(floor(p.x * .8 + k + 8. + .6 * n)) * n * exp(-d * d * (1500. - 900. * v)) * (.5 + 11. * v * v); } for (int i = 0; i < 8; i++) { vec4 h = uHits[i]; if (h.x > .1) continue; float x = (hash(h.z) * 2. - 1.) * span().x * .42; vec2 q = p - vec2(x, way(x, h.w)); c += stain(h.w) * exp(-dot(q, q) * 420.) * 22. * h.y; } return vec4(c - .05, 1.); }
