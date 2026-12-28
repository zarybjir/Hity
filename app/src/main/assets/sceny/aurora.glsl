// Polární záře nad horami: závěsy světla kreslí to, co zaznělo před chvílí, zpěv je zvedá.
vec3 veil(vec2 p, float T) {
  vec3 c = vec3(0);
  for (int i = 0; i < 4; i++) {
    float k = float(i), x = p.x * (.8 + .15 * k) + .22 * sin(p.x * 1.6 + uMove * .1 + k * 2.) + .1 * sin(p.y * 3. + uTime * .13 + k);
    float a = abs(fract(x * .21 + k * .27) * 2. - 1.), v = trail(.12 + .2 * k, a * .5), y0 = T * (-.18 + .16 * k) + .11 * sin(x * 2.3 + uTime * .16 + k * 1.7) + .06 * sin(x * 5.1 - uTime * .21);
    float h = p.y - y0, up = (.16 + .55 * v) * T * 2.; float ray = .55 + .45 * noise(vec2(x * 19. + k * 7., uTime * .35)); ray *= .7 + .5 * noise(vec2(x * 60., uTime * .6));
    float s = smoothstep(-.025, .02, h) * exp(-max(h, 0.) / up * 2.4) * ray * (.25 + 1.1 * v);
    c += mix(mix(uB, uA, k / 3.), uC, clamp(h / up, 0., 1.)) * s * .8;
  }
  return c;
}
vec3 scene(vec2 p, vec2 uv) {
  float T = tall(), hz = -T * .56; bool wet = p.y < hz; vec2 q = p; float d = hz - p.y;
  if (wet) { q.y = hz + d * 1.7; q.x += (noise(vec2(p.x * 4., d * 70. - uTime * .6)) - .5) * d * .25; }
  vec3 c = mix(mix(uBase, uB, .16), shade(.4), smoothstep(hz, T, q.y));
  vec2 g = q * 30.; float st = hash(floor(g)); c += uD * step(.96, st) * smoothstep(.15, 0., length(fract(g) - .5)) * (.35 + .5 * cap(st * .9));
  c += veil(q, T);
  for (int i = 0; i < 3; i++) { float k = float(i), n = fbm(vec2(q.x * (1.1 + k * .8) + k * 9., 2. + k)), rid = 1. - abs(2. * fbm(vec2(q.x * (1.6 + k) + 5. * k, 7.)) - 1.);
    float y = hz + (.32 - .1 * k) * T * (.35 + n * rid * 1.6), e = q.y - y; vec3 m = mix(shade(.35 + .18 * k), uB, .1 - .03 * k); float snow = edge(e) * smoothstep(.075, .0, -e - .03 * noise(vec2(q.x * 40., q.y * 30.))) * (1. - k * .45);
    c = mix(c, mix(m, mix(uB, uD, .6), snow * .5), edge(e)); }
  if (wet) c = c * .62 + uB * .03;
  return c;
}
