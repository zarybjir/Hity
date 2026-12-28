// Art deco: vějíře, jejichž pruhy rozsvěcují pásma.
vec3 scene(vec2 p, vec2 uv) {
  p *= 1. - .08 * uBlow.x;
  float s = .36; vec2 q = p / s; q.y += uMove * .06; vec3 c = uBase; float best = 9.; vec2 cell = vec2(0);
  for (int j = 0; j < 3; j++) { float row = floor(q.y * 2.) - float(j); float off = mod(row, 2.) * .5; vec2 at = vec2(floor(q.x - off + .5) + off, row * .5); float d = length(q - at); if (d < .5) { best = d; cell = at; } }
  if (best > 1.) return c;
  float r = best * 2., n = 6., ring = floor(r * n), f = abs(fract(r * n) - .5), far = length(cell * s - vec2(0, uMove * .06 * s)) * .36;
  float v = hist((ring + .5) / n * .8, far);
  c = mix(uBase, mod(ring, 2.) < 1. ? mix(uBase, uD, .28) : mix(uBase, uB, .2), .8);
  c = mix(c, mix(uA, uC, ring / n), smoothstep(.3, .8, v));
  float an = atan(q.x - cell.x, q.y - cell.y); if (ring > 3.) c = mix(c, uBase, .6 * smoothstep(.3, .45, abs(fract(an * 7.) - .5)) * step(.3, v));
  return mix(c, mix(uC, uA, .4), smoothstep(.40, .47, f));
}
