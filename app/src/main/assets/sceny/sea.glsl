// Noční moře: řady vln zvedá hudba, loďka se houpe s basy a maják krouží.
vec3 scene(vec2 p, vec2 uv) {
  float T = tall(), W = wide(), hz = T * .02; vec2 moon = vec2(-W * .48, T * .58);
  vec3 c = mix(mix(uBase, uA, .32), shade(.32), smoothstep(hz, T, p.y)); float md = length(p - moon) - .12; c += uD * .3 * exp(-max(md, 0.) * 7.) * (.6 + .5 * soft(.5));
  c = mix(c, mix(uD, uA, .12 + .25 * smoothstep(.45, .6, fbm((p - moon) * 9.))), edge(md));
  vec2 g = p * 24.; float st = hash(floor(g)); c += uD * step(.965, st) * smoothstep(.15, 0., length(fract(g) - .5)) * (.2 + .6 * cap(st)) * smoothstep(hz, T * .6, p.y);
  float cl = fbm(vec2(p.x * 1.4 - uTime * .02, p.y * 5.)); c = mix(c, mix(uBase, uB, .5), .5 * smoothstep(.5, .72, cl) * smoothstep(-.1, .3, p.y));
  vec2 lh = vec2(W * .62, hz + .3), q = p - lh; float an = atan(q.y, q.x), sw = uTime * .35; for (int i = 0; i < 2; i++) { float x = cos(sw + PI * float(i)); vec2 dir = normalize(vec2(x, .14 * sin(sw * 1.3) + .03)); float l = dot(q, dir), o = abs(dot(q, vec2(-dir.y, dir.x))); c += uC * .4 * step(0., l) * smoothstep(.02 + l * .13, 0., o) * exp(-l * .8) * abs(x); }
  float rock = p.y - hz - .1 + .5 * abs(q.x) * abs(q.x) * 6. - .03 * noise(vec2(p.x * 18., 3.)); c = mix(c, shade(.62), edge(rock)); float tw = max(abs(q.x) - .028 + .05 * q.y, abs(q.y + .1) - .11); c = mix(c, mod(floor(q.y * 24.), 2.) < 1. ? uA : uD, edge(tw) * .85); c = mix(c, uC, edge(length(q) - .022)); c = mix(c, shade(.6), edge(max(abs(q.x) + (q.y - .02) * .9 - .034, .02 - q.y)));
  for (int i = 0; i < 7; i++) {
    float k = float(i), z = k / 6., dir = mod(k, 2.) * 2. - 1., x = p.x + dir * uMove * (.025 + .05 * z) + k * 1.7, v = trail(.62 - z * .56, clamp(abs(p.x + .3 * dir) / W, 0., 1.) * .5);
    float base = mix(hz, -T * .8, z), f = 5.5 - 3.2 * z, am = (.008 + .03 * z) * (.6 + 2.2 * v), y = base + am * (1. - 2. * abs(sin(x * f + .4 * sin(x * 2.)))) + .016 * z * sin(x * 13.);
    if (i == 4) { float bx = -W * .28 + .1 * sin(uTime * .1), xb = bx + dir * uMove * (.025 + .05 * z) + k * 1.7, by = base + am * (1. - 2. * abs(sin(xb * f + .4 * sin(xb * 2.)))) * .6 + .035 + .012 * uBlow.x; vec2 b = (p - vec2(bx, by)) * rot(.12 * sin(uTime * .9) + .12 * (uPart.x - .5)); float hull = max(abs(b.x) - .13 - b.y * .45, max(b.y - .02 - .5 * b.x * b.x, -b.y - .035)); float mast = max(abs(b.x) - .004, abs(b.y - .13) - .12); float sail = max(max(b.x - .012, -b.x) - 0., 0.); float s1 = max(max(.012 - b.x, b.x * 1.6 + b.y - .245), .035 - b.y), s2 = max(max(b.x + .012, -b.x * 2.1 + b.y - .215), .035 - b.y); c = mix(c, uD, edge(s1)); c = mix(c, uA, edge(s2)); c = mix(c, shade(.7), edge(mast)); c = mix(c, mix(uC, uBase, .35), edge(hull)); c = mix(c, uD, edge(length(b - vec2(-.07, .0)) - .009)); }
    float d = p.y - y; vec3 w = mix(mix(uB, uBase, .25 + .1 * k), shade(.6), z * .55); float gl = exp(-pow((p.x - moon.x) / (.1 + .22 * z), 2.)) * smoothstep(.45, .85, noise(vec2(x * 34., p.y * 110. - uTime)));
    w += uD * gl * (.3 + .7 * uPart.y) * (1. - z * .5); w = mix(w, mix(uD, uB, .3), smoothstep(-.016 - .012 * v, 0., d) * (.35 + .5 * v)); c = mix(c, w, edge(d));
  }
  return c;
}
