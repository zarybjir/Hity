// Kaleidoskop: vzor se s údery otevírá a přetáčí.
vec3 scene(vec2 p, vec2 uv) {
  float r = length(p), a = atan(p.y, p.x) + uSpin * .13 + uMove * .05, n = 8.;
  a = abs(mod(a, 2. * PI / n) - PI / n);
  vec2 q = r * vec2(cos(a), sin(a)); q *= 1. / (1. + .28 * uBlow.x);
  float v1 = hist(.1, r * .35), v2 = hist(.45, r * .35), v3 = hist(.8, r * .35);
  q += .14 * vec2(sin(q.y * 6. + uMove * .6), cos(q.x * 5. - uMove * .5));
  vec3 c = uBase;
  float k = sin(q.x * 11. - uMove * 1.2) + sin(q.y * 13. + uMove * .7);
  c = mix(c, uB, smoothstep(-.03, .03, k - .9 + 2.1 * v1));
  c = mix(c, uA, edge(abs(fract(q.x * 2.2 - uMove * .22) - .5) - .33 * v2));
  c = mix(c, uC, edge(length(fract(q * 3.4 + vec2(uMove * .1, 0)) - .5) * .3 - .15 * v3 - .02));
  c = mix(c, uD, edge(abs(q.y - .11 - .28 * v1) - .012 - .03 * v2));
  return c;
}
