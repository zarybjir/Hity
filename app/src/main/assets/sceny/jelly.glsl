// Medúzy: zvon se stahuje do rytmu svého pásma, ramena vlají za ním a hlubinou padá světlo.
vec3 scene(vec2 p, vec2 uv) {
  float T = tall(); vec3 c = mix(shade(.5), mix(uBase, uB, .5), smoothstep(-.1, 1.1, uv.y));
  float ray = fbm(vec2(p.x * 2.2 - p.y * .8 + uTime * .05, uTime * .07)); c += uB * .32 * smoothstep(.45, .85, ray) * uv.y * uv.y * (.6 + .8 * soft(.5));
  for (int i = 0; i < 3; i++) { float k = float(i); vec2 g = p * (9. + 5. * k) + vec2(uTime * .1, uTime * (.12 + .05 * k)); vec2 id = floor(g); float h = hash(id + k * 7.); c += mix(uC, uD, h) * step(.93, h) * smoothstep(.13, 0., length(fract(g) - .5 + .3 * (vec2(hash(id + 3.), h) - .5))) * (.15 + .5 * band(h)); }
  for (int i = 0; i < 9; i++) {
    float k = float(i), z = .45 + .55 * fract(k * .618 + .37), b = .06 + .8 * fract(k * .381), v = soft(b), beat = band(b), t = uTime * (.5 + .2 * z) + k * 2.1;
    float push = sin(t * 1.4) * .5 + .5; push = push * push; float sq = 1. - .16 * push - .26 * beat;
    vec2 at = vec2((fract(k * .618 + uSeed * .13) * 2. - 1.) * wide() * .96 + .08 * sin(t * .3), mix(-T * .5, T * .62, fract(hash(k + 4.) + uTime * .011 * (1. + z))) + .035 * push);
    float R = (.095 + .085 * v) * z * 1.25; vec2 q = (p - at) * rot(.22 * sin(t * .37)) / R; q.x /= sq;
    vec3 col = mix(pick(k), uD, .25); float veil = (.25 + .55 * z) * (.6 + .8 * v);
    c += col * .16 * veil * exp(-dot(q, q) * .55) * (.5 + 1.2 * v);
    if (q.y < .3 && abs(q.x) < 1.6 && q.y > -4.6) for (int j = 0; j < 6; j++) {
      float s = (float(j) - 2.5) / 2.5, dn = max(0., .1 - q.y), x = s * .72 * (1. - .1 * dn) + (.07 + .06 * dn) * sin(dn * 2.1 - t * 2.4 + s * 3. + k) * smoothstep(0., 1., dn);
      float len = 2.4 + 1.6 * hash(k * 7. + float(j)) + 1.2 * v; c += col * veil * .55 * smoothstep(.09, .0, abs(q.x - x)) * smoothstep(len, len * .2, dn) * step(q.y, .1);
    }
    float rim = .06 * sin(q.x * 14. + t); float dome = length(q * vec2(1., 1.05 + .3 * push)) - 1.; float d = max(dome, -q.y - .02 + rim);
    float in1 = smoothstep(.04, -.04, d); float glow = pow(clamp(1. + dome, 0., 1.), 3.);
    c = mix(c, c * .55 + col * (.28 + .75 * glow + .3 * beat), in1 * veil);
    c += in1 * veil * uD * .4 * smoothstep(.1, 0., abs(fract(atan(q.x, q.y + .35) * 2.6 + .5) - .5)) * (.3 + v) * smoothstep(0., .8, length(q));
    c += in1 * uD * .3 * veil * smoothstep(.35, 0., length(q - vec2(-.35, .55)));
  }
  return c;
}
