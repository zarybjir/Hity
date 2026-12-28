// Klenba: průlet chodbou ze světelných prstenců. Každý je jeden okamžik skladby a jeho tvar kreslí pásma.
vec3 scene(vec2 p, vec2 uv) {
  vec3 c = vec3(0); float roll = uMove * .6, fr = fract(roll), n0 = floor(roll), T = uMove * .1; vec2 far = vec2(sin(T), .5 * cos(T * .8));
  for (int i = 0; i < 24; i++) {
    float k = float(i) + 1. - fr, id = n0 + float(i), z = .16 + k * .1 + k * k * .0065, age = clamp(k / 24., 0., 1.); vec2 q = p * z - .55 * (vec2(sin(z * .8 + T), .5 * cos(z * .7 + T * .8)) - far) * z * .5; float a = atan(q.y, q.x) + z * .5, r = length(q);
    if (r > .95) continue; float lo = tone(.07, age * .8).a, mi = tone(.4, age * .8).a, up = tone(.72, age * .8).a, v = (lo + mi + up) / 3.;
    float R = .4 + .1 * lo + .11 * lo * cos(2. * a + id * .09) + .09 * mi * cos(3. * a - id * .13 + T) + .05 * up * cos(7. * a + id * .21), d = abs(r - R) / z, w = .0022 + .0016 / z;
    float g = w / (d + w), lit = .55 + .45 * cos(a * 2. - id * .17 + uMove * .3); vec3 col = lamp(id * .024 + .14 * cos(a)); c += col * (g * g * 1.1 + .0028 / (d + .02)) * (.1 + 3.4 * v * v) * lit * exp(-k * .06) * smoothstep(0., 2., k);
  }
  return film(c * 1.25 + lamp(.4) * .1 * uPart.x * exp(-dot(p, p) * 3.));
}
