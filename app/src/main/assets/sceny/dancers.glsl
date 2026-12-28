// Papíroví tanečníci: vystřižené postavy mění s každou dobou pózu a vyskakují s kopákem.
float ang(float k, float j, float n) { return hash(k * 7.3 + j * 3.7 + n * 1.31); }
float man(vec2 q, float k, float s, float hop) {
  float n = floor(s), t = smoothstep(0., 1., fract(s)); 
  #define A(j) mix(ang(k, j, n), ang(k, j, n + 1.), t)
  float lean = (A(1.) - .5) * .5; vec2 hip = vec2(.05 * (A(2.) - .5), 0.), neck = hip + .3 * vec2(sin(lean), cos(lean)); float d = seg(q, hip, neck) - .062; d = smin(d, length(q - hip) - .075, .05);
  float hl = lean + (A(3.) - .5) * .7; float head = length((q - neck - .115 * vec2(sin(hl), cos(hl))) * vec2(1.12, .95)) - .066; d = min(smin(d, seg(q, neck, neck + .07 * vec2(sin(hl), cos(hl))) - .024, .03), head);
  for (int i = 0; i < 2; i++) { float sd = float(i) * 2. - 1., f = float(i) * 5.; vec2 sh = neck - .035 * vec2(sin(lean), cos(lean)) + vec2(sd * .035, 0.); float a1 = sd * (.35 + 2.5 * A(4. + f)), a2 = a1 + sd * (A(5. + f) * 1.9 - .5); vec2 el = sh + .155 * vec2(sin(a1), -cos(a1)), ha = el + .15 * vec2(sin(a2), -cos(a2)); d = smin(d, min(seg(q, sh, el) - .031, seg(q, el, ha) - .025), .03); d = min(d, length(q - ha) - .031);
    float l1 = sd * (.1 + 1.05 * A(6. + f) * A(6. + f) + .25 * hop), l2 = l1 - sd * (A(7. + f) * 1.1 * smoothstep(.15, .7, abs(l1))); vec2 kn = hip + vec2(sd * .035, -.02) + .2 * vec2(sin(l1), -cos(l1)), ft = kn + .2 * vec2(sin(l2), -cos(l2)); d = smin(d, min(seg(q, hip + vec2(sd * .035, -.02), kn) - .045, seg(q, kn, ft) - .032), .035); d = smin(d, seg(q, ft, ft + vec2(sd * .06, -.004)) - .022, .02); }
  return d;
}
float leaf(vec2 q, float k) { float r = length(q), a = atan(q.x, q.y); return r - .115 * (.62 + .38 * cos(a * (5. + floor(k * 3.)) )) * (1. + .25 * cos(a)); }
vec3 scene(vec2 p, vec2 uv) {
  float T = tall(), W = wide(); float px0 = (p.x + W) / .74, id = floor(px0); vec3 c = pick(id * 3. + floor(uSeed)); c = mix(uBase, c, .16 + .34 * step(.5, hash(id + 2.)) ); c = mix(c, uBase, .15 * smoothstep(.02, .0, abs(fract(px0) - .5) - .49));
  c *= .97 + .05 * noise(p * 90.);
  for (int i = 0; i < 14; i++) { float k = float(i); vec2 at = vec2((hash(k + uSeed) * 2. - 1.) * W, (hash(k * 2. + 5.) * 2. - 1.) * T); float v = band(hash(k) * .8 + .05); vec2 q = (p - at) * rot(k * 2. + .5 * sin(uMove * .4 + k)) / (.75 + .7 * v); if (length(q) > .19) continue; float d = leaf(q, hash(k + 9.)); vec3 l = mix(pick(k + 1.), uBase, .25); c = mix(c, c * .8, .4 * edge(leaf(q + vec2(-.008, .01), hash(k + 9.)))); c = mix(c, l, edge(d) * .9); }
  float N = floor(W * 2. / .46); float sp = 2. * W / N, i0 = floor((p.x + W) / sp);
  for (int j = -1; j <= 1; j++) { float k = i0 + float(j); if (k < 0. || k >= N) continue; float s = uSpin * .5 + k * .37 + .15 * sin(uTime + k), hop = max(uBlow.x * (.5 + .5 * hash(k)), band(.05 + .06 * mod(k, 9.)) * .6), sc = T * 1.34;
    vec2 q = (p - vec2(-W + (k + .5) * sp, -T * .13 + .17 * T * hop)) / sc; if (abs(q.x) > .5 || abs(q.y) > .62) continue; float d = man(q, k + floor(uSeed), s, hop) * sc, sh = man(q + vec2(-.022, .028), k + floor(uSeed), s, hop) * sc; vec3 m = pick(k + 1.); if (distance(m, uBase) < .3) m = tint(.8); c = mix(c, c * .62, .5 * smoothstep(.012, -.012, sh)); c = mix(c, m * (.97 + .05 * noise(p * 70.)), edge(d)); }
  return c;
}
