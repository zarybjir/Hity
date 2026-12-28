// Let hvězdami: rychlost udávají basy, délku stop síla skladby.
vec3 scene(vec2 p, vec2 uv) {
  float r = length(p) + 1e-4, a = atan(p.y, p.x); vec3 c = mix(uBase, uB, .22 * exp(-r * 1.4) * (.5 + uPart.x));
  for (int i = 0; i < 4; i++) {
    float k = float(i), n = 46. + 22. * k, s = (a / (2. * PI) + .5) * n, id = floor(s), h = hash(id + k * 71.), sp = .35 + .65 * hash(id + k * 17.);
    float z = fract(h + uMove * .3 * sp + .0), head = pow(z, 2.6) * 2.8, len = (.03 + .5 * uEnergy * sp + .55 * uBlow.x) * head;
    float w = abs(fract(s) - .5) / n * 2. * PI * r, t = (r - head + len) / max(len, .001), v = band(h * .85);
    float on = step(0., t) * step(t, 1.) * smoothstep(.0016 + .011 * head * (.4 + v), .0, w);
    c = mix(c, mix(pick(h * 17.), uD, t * t * .7), on * smoothstep(0., .1, z) * (.35 + .65 * t));
  }
  for (int i = 0; i < 8; i++) { vec4 h = uHits[i]; c = mix(c, uA, .5 * edge(abs(r - uCard - h.x * h.x * 2.6) - .004 - .02 * h.x) * smoothstep(1., .1, h.x) * min(1., h.y * 1.6)); }
  return c;
}
