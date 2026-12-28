// SVETLO
// Kintsugi: popraskaný kámen, v jehož spárách proudí roztavené zlato. Zvuk běží prasklinami od kartičky ven.
vec3 crack(vec2 x) { // vzdálenost od spáry, číslo kamene
  vec2 n = floor(x), f = fract(x), mg, mr; float md = 8.;
  for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) { vec2 g = vec2(i, j), r = g + .15 + .7 * hash2(n + g + 40.) - f; float d = dot(r, r); if (d < md) { md = d; mr = r; mg = g; } }
  float e = 8.; for (int j = -2; j <= 2; j++) for (int i = -2; i <= 2; i++) { vec2 g = mg + vec2(i, j), r = g + .15 + .7 * hash2(n + g + 40.) - f; vec2 q = r - mr; if (dot(q, q) > 1e-4) e = min(e, dot(.5 * (mr + r), normalize(q))); }
  return vec3(e, n + mg);
}
vec3 scene(vec2 p, vec2 uv) {
  float r = length(p); vec2 q = p + .035 * (vec2(noise(p * 9.), noise(p * 9. + 40.)) - .5) + .012 * (vec2(noise(p * 31.), noise(p * 31. + 9.)) - .5) + uSeed * 3.1; vec3 a = crack(q * 2.6), b = crack(q * 7.3 + 5.); float ha = hash(a.yz), hb = hash(b.yz), d = a.x / 2.6, d2 = b.x / 7.3;
  float run = trail(.08 + .8 * noise(p * 1.7 + 7.), clamp(r * .28, 0., 1.)), heat = clamp(.12 + 1.25 * run * run + shock(r, 1.2) * .7, 0., 1.6), flow = noise(p * 14. - normalize(p + 1e-3) * uMove * 1.6) * .5 + .5;
  vec2 tl = hash2(a.yz + 3.) - .5; float grain = fbm(p * 9. + ha * 30.), fine = noise(p * 90.); vec3 st = mix(vec3(.012, .013, .02), vec3(.062, .058, .066), grain) * (.65 + .7 * ha) * (.8 + .35 * fine); st *= 1. + 1.6 * dot(tl, p); float bev = smoothstep(.05, .0, d); st *= 1. - .55 * bev; st += vec3(.5, .55, .7) * .035 * smoothstep(.75, .9, noise(p * 4. + ha * 60. + grain * 3.)) ;
  float w = .006 + .016 * run * (.6 + .6 * noise(p * 5.)), inner = step(.55, ha), w2 = .0015 + .005 * run; float m = smoothstep(w + px(), w - px(), d), m2 = inner * smoothstep(w2 + px(), w2 - px(), d2); vec3 gold = mix(mix(vec3(.55, .07, .01), uA * uA * 1.3, smoothstep(.1, .7, heat * flow)), vec3(1.5, 1.25, .7), smoothstep(.6, 1.4, heat * flow));
  float dome = sqrt(max(0., 1. - pow(d / w, 2.))); vec3 c = st; c += mix(uA * uA, uC * uC, .5) * (exp(-d * 24.) * .8 + exp(-d * 8.) * .1) * heat * (.4 + grain); c += uC * uC * inner * exp(-d2 * 60.) * heat * .3; c = mix(c, gold * (.35 + 1.5 * heat) * (.55 + .6 * dome), m); c = mix(c, gold * (.4 + 1.2 * heat), m2 * (1. - m));
  vec2 u = p * 11. - vec2(0, uMove * .5); vec2 id = floor(u), h = hash2(id * 1.37); float l = length(fract(u) - .3 - .4 * h); c += vec3(1.4, .8, .3) * step(.86, hash(id * 1.9 + 4.)) * smoothstep(.09 * h.x + .03, 0., l) * (.3 + 2. * uPart.z); return deep(c * 1.25);
}
