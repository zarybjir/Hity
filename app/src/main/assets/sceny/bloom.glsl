// Květy: okvětní lístky se rozvírají s hlasem, každý věnec patří jinému pásmu.
vec4 flower(vec2 p, float R, float k, float open) {
  float r0 = length(p) / R, a0 = atan(p.y, p.x); vec4 o = vec4(0); if (r0 > 1.6) return o;
  for (int j = 0; j < 6; j++) {
    float l = float(j), n = 13. - l * 1.6 - mod(l, 2.); n = floor(n); float b = .75 - l * .12, v = soft(clamp(b, .05, .9)), size = (1.12 - l * .165) * (.6 + .4 * open) * (.86 + .3 * v);
    float a = a0 + l * .7 + k + (.05 + .02 * l) * sin(uTime * .3 + l + k) , s = a / (2. * PI) * n, id = floor(s), f = (fract(s) - .5) * 2.;
    float sz = size * (.93 + .12 * hash(id + l * 9. + k)), tip = sz * (1. - .42 * pow(abs(f), 2.6) + .035 * cos(f * 9.)); float d = (r0 - tip) * R;
    float vein = .06 * sin(f * 22.) * smoothstep(.2, 1., r0 / sz), sh = .52 + .5 * smoothstep(.15, 1., r0 / sz) + vein - .22 * smoothstep(.6, 1., abs(f));
    vec3 col = mix(pick(k), mix(pick(k), uD, .65), smoothstep(.45, 1.05, r0 / sz) * .8 + .05 * l) * sh;
    o.rgb *= mix(1., .62, smoothstep(.05, .0, d / R) * (1. - edge(d))); o.a = max(o.a, .3 * smoothstep(.05, 0., d / R)); float m = edge(d); o.rgb = mix(o.rgb, col, m); o.a = max(o.a, m);
  }
  float c = r0 - .13 - .04 * uBlow.x; vec2 g = p / R * 34.; float dot1 = smoothstep(.45, .2, length(fract(g) - .5)); vec3 mid = mix(uC, uD, dot1 * .7) * (.75 + .3 * dot1); o.rgb = mix(o.rgb, mid, edge(c * R)); return o;
}
vec3 scene(vec2 p, vec2 uv) {
  float T = tall(); vec3 c = mix(uBase, shade(.3), .8 * smoothstep(.2, 1.4, length(p / vec2(wide(), T)))); c = mix(c, uB, .14 * fbm(p * 2. + uTime * .03));
  for (int i = 0; i < 14; i++) { float k = float(i), x = (fract(k * .618 + .1) * 2. - 1.) * wide() * 1.05, s = mod(k, 2.) * 2. - 1.; float t = (p.y * s + T) / (2. * T), sway = .1 * sin(uTime * .25 + k * 1.3) * t * t + .16 * sin(k * 5.) * t; float w = .006 * (1.2 - t); vec3 g = mix(uB, uBase, .35); float d = abs(p.x - x - sway) - w; float top = .35 + .55 * hash(k + 1.);
    if (abs(p.x - x - sway) > .22) continue; c = mix(c, g, edge(d) * step(t, top)); for (int j = 0; j < 4; j++) { float h = top * (.25 + .22 * float(j)), sd = mod(float(j), 2.) * 2. - 1.; vec2 q = p - vec2(x + .1 * sin(uTime * .25 + k * 1.3) * h * h + .16 * sin(k * 5.) * h, (h * 2. * T - T) * s); q.x *= sd; q *= rot(-.6 * s); q.x -= .055; float lf = length(q * vec2(1., 3.2 + 1. * sin(k))) - .055; c = mix(c, mix(g, uC, .12 + .2 * smoothstep(0., .02, q.y)), edge(lf)); } }
  for (int i = 0; i < 7; i++) { float k = float(i), sd = mod(k, 2.) * 2. - 1.; vec2 at = i == 6 ? vec2(0) : vec2(sd * wide() * (.3 + .27 * floor(k * .5) + .05 * hash(k + uSeed)), T * (hash(k * 3. + uSeed) - .5) * 1.15);
    float v = soft(.2 + .1 * k), open = clamp(.35 + .75 * v + .2 * sin(uTime * .2 + k), 0., 1.2), R = (i == 6 ? uCard * 1.75 : .19 + .11 * hash(k + uSeed * 2.)) * (.92 + .16 * v + .05 * uBlow.x);
    vec4 f = flower((p - at) * rot(.1 * sin(uTime * .17 + k)), R, k + floor(uSeed), open); c = mix(c, f.rgb, f.a); }
  return c;
}
