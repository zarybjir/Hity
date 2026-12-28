// Střepy: rány je roztrhnou od středu, barvu jim dává jejich pásmo.
vec3 scene(vec2 p, vec2 uv) {
  float push = 0.; for (int i = 0; i < 8; i++) { vec4 h = uHits[i]; float q = length(p) - h.x * 2.4; push += .13 * h.y * exp(-q * q * 9.) * exp(-h.x * 2.2); }
  vec2 u = p - normalize(p + 1e-4) * push, q = u * 4.2 + uSeed, g = floor(q), f = fract(q); float d1 = 9., d2 = 9.; vec2 id = vec2(0), at = vec2(0);
  for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) { vec2 o = vec2(x, y), c = g + o, r = o + .5 + .42 * sin(uMove * .25 + 6.28 * vec2(hash(c), hash(c + 9.))) - f; float d = dot(r, r); if (d < d1) { d2 = d1; d1 = d; id = c; at = r; } else if (d < d2) d2 = d; }
  float n = hash(id), v = band(n * .85), e = sqrt(d2) - sqrt(d1), lit = .5 + .5 * dot(normalize(at + 1e-4), normalize(vec2(cos(n * 40.), sin(n * 40.))));
  vec3 k = pick(n * 21.), c = mix(mix(uBase, k, .3 + .2 * lit), mix(k, uD, .25 * lit), smoothstep(.2, .95, v) * .85);
  c *= .82 + .3 * lit; float gap = .03 + .5 * push + .02 * uBlow.x;
  return mix(shade(.55), c, smoothstep(gap, gap + .035, e));
}
