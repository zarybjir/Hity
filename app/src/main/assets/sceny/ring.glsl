// Kruhový analyzátor kolem kartičky, zvuk se od něj šíří do stran.
vec3 scene(vec2 p, vec2 uv) {
  float r = length(p), a = abs(atan(p.x, -p.y)) / PI, r0 = uCard * 1.2 + .07 * uBlow.x;
  float away = max(0., r - r0), v = hist(a * .9, away * .42);
  vec3 c = mix(uBase, mix(uB, uC, clamp(away * .7, 0., 1.)), v * v * .75 * exp(-away * .55));
  for (int i = 0; i < 8; i++) { vec4 h = uHits[i]; float d = abs(r - r0 - h.x * 1.5) - .012 * h.y * (1. + h.x * 2.); c = mix(c, pick(h.w), edge(d) * smoothstep(1.4, .1, h.x) * min(.85, h.y * 1.5)); }
  float n = 64., s = a * n, id = (floor(s) + .5) / n, len = band(id * .92) * .36 + .015;
  float bar = step(r0, r) * step(r, r0 + len) * step(abs(fract(s) - .5), .33);
  c = mix(c, mix(uA, uD, clamp((r - r0) / .36, 0., 1.)), bar);
  return mix(c, uD, edge(abs(r - r0 - cap(id * .92) * .36 - .03) - .006) * step(abs(fract(s) - .5), .33));
}
