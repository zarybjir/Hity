// Slunce: paprsky šlehají podle pásem, kotouč pulzuje s basy.
vec3 scene(vec2 p, vec2 uv) {
  float r = length(p), a = atan(p.x, p.y) + uMove * .07, n = 28., s = a / (2. * PI) * n, id = floor(s), f = abs(fract(s) - .5);
  float b = abs(mod(id, n) - n * .5) / (n * .5) * .85 + .03, v = band(b), r0 = uCard * 1.18 + .07 * uBlow.x + .04 * uPart.x;
  vec3 c = mod(id, 2.) < 1. ? uBase : mix(uBase, uB, .55);
  float len = r0 + .08 + 2.2 * v * v + .12 * v;
  float w = .47 * smoothstep(len, len * .55, r);
  c = mix(c, mix(uA, uB, clamp((r - r0) / max(len, .1), 0., 1.)), smoothstep(.02, -.02, f - w));
  c = mix(c, uC, smoothstep(.02, -.02, f - .22 * smoothstep(len * .8, len * .3, r)) * step(.4, v));
  for (int i = 0; i < 8; i++) { vec4 h = uHits[i]; c = mix(c, uD, edge(abs(r - r0 - h.x * 1.2) - .008) * smoothstep(1., 0., h.x) * min(1., h.y * 1.6)); }
  c = mix(c, uD, edge(r - r0 - .025)); c = mix(c, uA, edge(r - r0)); return mix(c, uC, edge(r - r0 * .93));
}
