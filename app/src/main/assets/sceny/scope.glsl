// Osciloskop přes celou šířku, stopy stoupají a klesají do ztracena.
vec3 scene(vec2 p, vec2 uv) {
  float f = uDt * 60., side = sign(p.y);
  vec2 q = vec2(p.x * (1. - .006 * f * (1. + uBlow.x)), p.y - side * (.006 + .014 * uPart.x) * f * smoothstep(0., .08, abs(p.y)));
  q.x += .003 * f * sin(p.y * 14. + uMove * 2.);
  vec3 c = mix(prev(q), uBase, (.07 + .04 * abs(p.y)) * f);
  for (int i = 0; i < 3; i++) {
    float k = float(i), y = wave(abs(fract(uv.x * (.5 + .2 * k) + .13 * k) * 2. - 1.)) * (.3 + .6 * uPart[i]) * (1. - .2 * k);
    float d = abs(p.y - y) / (1. + 2. * abs(dFdx(y)) / px());
    c = mix(c, pick(k + floor(uSpin / 8.)), smoothstep(.012 + .03 * uBlow[i], .002, d) * (1. - .25 * k));
  }
  return c;
}
