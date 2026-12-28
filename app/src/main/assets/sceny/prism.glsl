// SVETLO
// Hranol: bílý paprsek vstoupí do skla pod kartičkou a na druhé straně se rozloží na zvuk. Každá barva je jedno pásmo.
vec3 scene(vec2 p, vec2 uv) {
  float sw = .05 * sin(uMove * .13), H = uCard * 1.42; vec2 c0 = vec2(0, -.04); vec3 c = uBase * uBase + lamp(.3) * .012 * fbm(p * 2. + uMove * .06); float dust = .55 + .9 * pow(fbm(p * vec2(3., 5.) + vec2(-uMove * .16, uMove * .05)), 1.4);
  vec2 e = p - vec2(H * .22, .02), en = vec2(-H * .28, -.03); float a = atan(e.y, e.x), S = .62, u = a / S * .5 + .5 + sw, D = length(e);
  if (e.x > 0. && u > -.1 && u < 1.1) { float v = hist(.04 + .86 * clamp(u, 0., 1.), D * .2), s = smoothstep(-.02, .04, u) * smoothstep(1.02, .96, u), th = clamp(1. - u, 0., 1.) * .78; vec3 m = spec(1. - th); float ray = .55 + .45 * noise(vec2(a * 160., uMove * .3)) + .5 * smoothstep(.6, .9, noise(vec2(a * 46., 3. - uMove * .2))); float rings = .75 + .25 * sin(D * 46. - uMove * 9. + v * 4.);
    c += m * s * (.24 + 2.1 * v * v * rings) * ray * dust / (.45 + .55 * D); c += (m + .5) * s * pow(v, 6.) * 1.1 * ray; }
  float yb = en.y + (p.x - en.x) * .2, bw = .007 + .006 * uPart.x; if (p.x < en.x + .1) { float d = abs(p.y - yb), v = trail(.12, clamp((en.x - p.x) * .3, 0., 1.)); c += vec3(1, .97, .92) * (smoothstep(bw + .004, bw * .4, d) * 1.6 + .006 / (d + .02) * exp(-d * 5.) * dust * (.5 + 1.8 * v)) * smoothstep(.1, -.05, p.x - en.x); }
  vec2 q = p - c0; q.x = abs(q.x); vec2 n = normalize(vec2(1.732, 1.)); float tri = max(dot(q, n) - H * .5, -q.y - H * .5); float in1 = smoothstep(px(), -px(), tri); float rim = abs(tri);
  float k = clamp((p.x - en.x) / (H * .5), 0., 1.), yi = mix(en.y, .02, k), wi = mix(.01, .1, k); float di = (p.y - yi) / wi; vec3 inside = vec3(.02, .03, .05) + spec(1. - clamp(.5 - di * .5, 0., 1.) * .78) * exp(-di * di * 1.6) * (.5 + 1.3 * uPart.x) * step(en.x, p.x) + lamp(p.y * 1.5 + uMove * .03) * .09 * smoothstep(.0, .5, noise(p * vec2(3., 9.) + uMove * .1)); c = mix(c, inside, in1 * .82);
  c += vec3(.8, .92, 1.) * (smoothstep(.006, .0, rim) * (.65 + uBlow.x) + in1 * .15 * exp(-rim * 22.) + .0016 / (rim + .012) * (.4 + uBlow.x)); c += spec(p.y * 1.2 + .5) * in1 * exp(-rim * 40.) * .5;
  for (int i = 0; i < 2; i++) { float f = float(i), s = 8. + 9. * f; vec2 g = p * s - vec2(uMove * (.4 + .3 * f), 0); vec2 id = floor(g), h = hash2(id * 1.37 + f * 7.); c += (e.x > 0. ? spec(1. - clamp(1. - u, 0., 1.) * .78) : vec3(.8)) * step(.7, hash(id * 1.7 + 2.)) * smoothstep(.1 * h.x + .02, 0., length(fract(g) - .25 - .5 * h)) * (.15 + 1.6 * uPart.z) * smoothstep(1.4, .8, abs(u * 2. - 1.) * step(0., e.x) + .8 * step(e.x, 0.) + abs(p.y - yb) * 2. * step(e.x, 0.)); }
  return deep(c * 1.1);
}
