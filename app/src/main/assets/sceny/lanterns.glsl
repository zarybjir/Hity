// Lampiony nad jezerem: každý svítí svým pásmem, zpěv je rozžíhá a hladina je zrcadlí.
vec3 sky(vec2 p, float hz) {
  float T = tall(), h = (p.y - hz) / (T - hz); vec3 c = mix(mix(uBase, uB, .55), shade(.45), smoothstep(0., .9, h));
  c += uA * .22 * exp(-h * 5.) * (.5 + soft(.5));
  vec2 g = p * 26.; float st = hash(floor(g)); c += step(.965, st) * smoothstep(.16, .0, length(fract(g) - .5)) * (.35 + .35 * sin(uTime * (1. + st * 3.) + st * 90.)) * smoothstep(.1, .5, h);
  float m1 = hz + .05 + .1 * fbm(vec2(p.x * 1.7 + 3., 1.)), m2 = hz + .01 + .07 * fbm(vec2(p.x * 3.1 + 9., 4.));
  c = mix(c, mix(uBase, uB, .28), edge(p.y - m1)); c = mix(c, shade(.55), edge(p.y - m2));
  for (int i = 0; i < 22; i++) {
    float k = float(i), z = .4 + .75 * fract(k * .618 + .2), b = .05 + .85 * hash(k + 2.), v = soft(b);
    float life = fract(hash(k + uSeed) + uTime * (.012 + .012 * z)), y = hz - .05 + life * (T - hz + .3) + .035 * v;
    vec2 at = vec2((fract(k * .381 + uSeed) * 2. - 1.) * wide() * 1.04 + .07 * sin(uTime * .23 + k * 2.) * z, y), q = (p - at) / (.105 * z); if (dot(q, q) > 14.) continue;
    q *= rot(.12 * sin(uTime * .5 + k)); float w = .52 + .1 * q.y - .12 * q.y * q.y, d = max(abs(q.x) - w, abs(q.y) - .72) * .105 * z;
    float on = smoothstep(0., .08, life) * smoothstep(1., .85, life), lit = .38 + 1.35 * v * v + .3 * uPart.y;
    vec3 warm = mix(uA, uC, hash(k + 5.) * .6);
    c += warm * exp(-max(d, 0.) * (24. / z)) * .5 * lit * on * z;
    vec3 body = mix(warm * .55, uD, clamp(lit * exp(-dot(q - vec2(0, -.35), q - vec2(0, -.35)) * 1.5), 0., 1.));
    body *= 1. - .18 * smoothstep(.75, 1., abs(fract(q.y * 3.) * 2. - 1.)) - .2 * smoothstep(.4, .52, abs(q.x) / w * .5);
    c = mix(c, body, edge(d) * on);
  }
  return c;
}
vec3 scene(vec2 p, vec2 uv) {
  float hz = -tall() * .5; if (p.y > hz) return sky(p, hz);
  float d = hz - p.y, n = noise(vec2(p.x * 3., d * 60. - uTime * .7)) - .5;
  vec2 q = vec2(p.x + n * (.02 + d * .22) * (1. + uPart.x), hz + d * 1.5 + .004);
  vec3 c = sky(q, hz) * .72; float gl = smoothstep(.72, .9, noise(vec2(p.x * 7. + uTime * .2, d * 90. - uTime)));
  return mix(c, uC, gl * .16 * uPart.y * exp(-d * 3.)) * (1. - d * .5);
}
