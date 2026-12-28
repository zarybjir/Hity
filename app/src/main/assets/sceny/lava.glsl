// Lávová lampa: každá kapka patří jednomu pásmu a s ním roste.
vec3 scene(vec2 p, vec2 uv) {
  float s = 0., w = wide(); vec3 mixc = vec3(0); float sum = 0.; vec2 grad = vec2(0);
  for (int i = 0; i < 13; i++) {
    float k = float(i), b = abs(k - 6.) / 6.5 * .85 + .03;
    vec2 at = vec2(w * (k - 6.) / 6.5 + .2 * sin(uMove * (.3 + .2 * hash(k)) + k * 2.4), .46 * sin(uMove * (.21 + .1 * hash(k + 9.)) + k * 1.7) * uRes.y / min(uRes.x, uRes.y));
    float r = .05 + .17 * tone(b, 0.).a * (1.15 - b * .5) + .07 * band(b) + (abs(k - 6.) < 2.5 ? .06 * uBlow.x : 0.);
    vec2 d = p - at; float q = r * r / (dot(d, d) + .0004); s += q; grad += -2. * d * q / (dot(d, d) + .0004);
    float e = q * q; mixc += pick(k) * e; sum += e;
  }
  vec3 blob = mixc / max(sum, 1e-4), c = mix(uBase, blob, .22 * smoothstep(.25, 1., s));
  float in1 = smoothstep(.97, 1.03, s); c = mix(c, blob, in1);
  c = mix(c, mix(blob, tint(.0), .25), smoothstep(1.55, 1.62, s) * .8);
  c = mix(c, mix(blob, uD, .55), smoothstep(2.9, 3., s));
  float l = dot(normalize(grad + 1e-4), normalize(vec2(-.5, .8)));
  return c + in1 * (1. - smoothstep(1.03, 1.7, s)) * max(0., -l) * .25;
}
