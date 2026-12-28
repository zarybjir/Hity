// Tunel, ve kterém každý zvuk vznikne v dálce a proletí kolem.
vec3 scene(vec2 p, vec2 uv) {
  p += .06 * vec2(sin(uMove * .7), cos(uMove * .9));
  float r = pow(pow(abs(p.x * .62), 4.) + pow(abs(p.y), 4.), .25) + 1e-4, a = atan(p.y, p.x) / PI;
  float z = .22 / r, age = clamp(1.05 - z * .62, 0., 1.);
  float sec = 16., u = fract((a + 1.) * .5 + .02 * uMove) * sec, id = floor(u), f = abs(id + .5 - sec * .5) / (sec * .5);
  float v = hist(f * .85 + .04, age);
  float deep = floor(z * 5. + uMove * 1.4), check = mod(deep + id, 2.);
  vec3 c = mix(uBase, pick(id * .5 + deep), .16 + .12 * check);
  c = mix(c, mix(pick(deep), uD, v * v * .4), smoothstep(.3, .75, v));
  float line = min(abs(fract(z * 5. + uMove * 1.4) - .5), 9.); c = mix(c, uBase, smoothstep(.44, .5, line) * .7 + smoothstep(.46, .5, abs(fract(u) - .5)) * .5);
  return mix(uBase, c, smoothstep(.02, .3 + .1 * uBlow.x, r));
}
