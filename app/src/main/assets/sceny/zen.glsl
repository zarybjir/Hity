// Zenová zahrada: hrábě vedou písek kolem kamenů, vlna hudby běží po rýhách a padají okvětní lístky.
float sand(vec2 p) {
  float w = 0., far = 9.;
  for (int i = 0; i < 5; i++) { float k = float(i); vec2 at = i == 0 ? vec2(0) : vec2((k < 2.5 ? -1. : 1.) * wide() * (.42 + .4 * mod(k, 2.)), (hash(k + uSeed) - .5) * tall() * 1.1); float R = i == 0 ? uCard * 1.12 : .1 + .05 * hash(k * 3. + uSeed); float d = length((p - at) * vec2(1., i == 0 ? 1. : 1.2)) - R; far = smin(far, d, .16); }
  float v = trail(.15 + .6 * clamp(far * .8, 0., 1.), clamp(far * .6, 0., 1.));
  float ring = far * 30., line = (p.y + .05 * sin(p.x * 1.4 + uSeed) + .012 * v * sin(p.x * 9. - uMove)) * 30.;
  float mixr = smoothstep(.34, .2, far); w = mix(sin(line * PI * .9), sin(ring * PI * .9 - uTime * .25), mixr);
  return w * (.55 + .75 * v);
}
vec3 scene(vec2 p, vec2 uv) {
  float e = .0035; float h = sand(p); vec2 g = vec2(sand(p + vec2(e, 0)) - h, sand(p + vec2(0, e)) - h) / e * .011;
  float li = dot(normalize(vec3(-g, 1.)), normalize(vec3(-.55, .65, .75)));
  vec3 lightc = uDark > .5 ? mix(uBase, uD, .2) : uBase; vec3 c = lightc * (.52 + .62 * li) + (hash(floor(gl_FragCoord.xy)) - .5) * .035;
  float cloud = fbm(p * 1.3 + uTime * .04); c *= .9 + .2 * smoothstep(.35, .65, cloud);
  for (int i = 1; i < 5; i++) { float k = float(i); vec2 at = vec2((k < 2.5 ? -1. : 1.) * wide() * (.42 + .4 * mod(k, 2.)), (hash(k + uSeed) - .5) * tall() * 1.1); float R = .1 + .05 * hash(k * 3. + uSeed); if (length(p - at) > R * 1.8) continue;
    vec2 q = (p - at) * vec2(1., 1.2) / R; float a = atan(q.y, q.x), r = length(q) * (1. + .1 * sin(a * 3. + k) + .05 * sin(a * 7. + k * 2.));
    c *= 1. - .45 * smoothstep(1.35, .8, length(q - vec2(.22, -.25)));
    vec3 n = normalize(vec3(q * .9, sqrt(max(0., 1.02 - r * r)))); float l = max(0., dot(n, normalize(vec3(-.5, .6, .6)))); float gr = fbm(q * 5. + k * 3.);
    vec3 st = mix(shade(.72), uB, .22) * (.35 + .9 * l) * (.75 + .5 * gr); st = mix(st, uC * (.4 + .6 * l), .5 * smoothstep(.5, .62, fbm(q * 2.2 + 8. * k)) * smoothstep(.2, .7, n.y)); if (uDark < .5) st = mix(vec3(.23, .23, .25), uB, .2) * (.45 + 1.1 * l) * (.75 + .5 * gr);
    c = mix(c, st, smoothstep(1.02, .98, r)); }
  for (int i = 0; i < 16; i++) { float k = float(i), t = uTime * (.045 + .03 * hash(k)) + hash(k + 8.), n = floor(t), f = fract(t); vec2 at = vec2((hash(k * 3. + n * 1.7) * 2. - 1.) * wide() + .25 * f + .06 * sin(f * 14. + k), tall() * (1.1 - 2.2 * f)); float s = .02 + .014 * hash(k + 2.) + .012 * band(hash(k) * .8);
    if (length(p - at) > .1) continue; vec2 q = (p - at) * rot(f * 9. + k); q.x *= 1.35 + .8 * sin(f * 17. + k); float d = max(length(q - vec2(0, s * .4)) , length(q + vec2(0, s * .4))) - s; vec2 q2 = q + vec2(.012, -.014); float d2 = max(length(q2 - vec2(0, s * .4)), length(q2 + vec2(0, s * .4))) - s; c *= 1. - .22 * smoothstep(.012, -.012, d2); c = mix(c, mix(uA, uD, .2 + .3 * hash(k)), edge(d)); }
  return c;
}
