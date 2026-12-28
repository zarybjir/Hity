// Velký analyzátor se segmenty a padajícími špičkami.
vec3 scene(vec2 p, vec2 uv) {
  float n = floor(uRes.x / min(uRes.x, uRes.y) * 13.), x = uv.x * n, id = (floor(x) + .5) / n * .96 + .02, g = abs(fract(x) - .5);
  float H = uRes.y / min(uRes.x, uRes.y), v = pow(band(id), 1.35) * .96, k = pow(cap(id), 1.35) * .96, s = 1. / floor(20. * H);
  vec3 c = mix(uBase, tint(.1), soft(id) * smoothstep(1., 0., uv.y));
  float cell = (floor(uv.y / s) + .5) * s, body = step(g, .4) * step(.16, fract(uv.y / s));
  vec3 col = cell < .45 ? mix(uA, uB, cell / .45) : mix(uB, uC, (cell - .45) / .55);
  c = mix(c, tint(.07), body);
  c = mix(c, mix(col, uD, .35 * uBlow.x * step(id, .3)), body * step(cell, v));
  float top = (floor(k / s) + .5) * s;
  return mix(c, uD, step(g, .4) * step(abs(uv.y - top), s * .28));
}
