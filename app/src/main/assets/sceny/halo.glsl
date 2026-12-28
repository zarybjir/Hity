// SVETLO
// Svatozář: paprsky ze světelných bodů vystřelují z prstence kolem kartičky a doznívají do dálky.
vec3 scene(vec2 p, vec2 uv) {
  float r = length(p), R = uCard * 1.32, a = atan(p.x, p.y) / PI, n = 72., s = a * n * .5 + .02 * uMove, id = floor(s), f = fract(s) - .5, u = abs(mod((id + .5) / n * 2. + 1., 2.) - 1.), b = .03 + .85 * u, ang = 2. * PI / n; vec3 c = uBase * uBase + neon(.62) * .035 * exp(-r * 1.1) * (.6 + uPart.x);
  c += neon(.55) * .05 * pow(max(0., noise(vec2(a * 9. + uMove * .05, 1.)) * noise(vec2(a * 23., uMove * .1))), 1.5) * 3. * exp(-r * .5); vec2 bk = p * 3.2 + vec2(uMove * .05, 0); vec2 bi = floor(bk), bh = hash2(bi); c += neon(bh.x) * step(.8, hash(bi + 9.)) * smoothstep(.34, .0, length(fract(bk) - .5) + .1 * bh.y) * .13 * (.4 + 1.5 * soft(bh.y * .8));
  float g = max(r - R, 0.), dr = .021, k = floor(g / dr), rr = R + (k + .5) * dr, age = clamp(k * dr * .62, 0., 1.), v = band(b), h = hist(b, age), top = .03 + .42 * v * v; float lit = step(k * dr, top); vec2 cell = vec2(r - rr, f * ang * rr); float grow = min(.0094, .42 * ang * rr) * (.55 + .45 * h) * (1. + .5 * lit * v), dot1 = smoothstep(grow + px(), grow - px() * .3, length(cell)) * step(R, r);
  vec3 m = mix(neon(.5), neon(.88), clamp(g * 2.2, 0., 1.)); c += m * dot1 * (lit * (1.0 + 3.2 * v) + (.16 + 1.5 * h * h * h) * exp(-g * .55)); c += (m + .4) * dot1 * 2. * smoothstep(dr * 1.6, 0., abs(k * dr - floor(cap(b) * cap(b) * .42 / dr) * dr - .03));
  for (int i = 0; i < 6; i++) { float q = R - .012 - .021 * float(i), e = abs(r - q); float w = .0035 + .005 * soft(.08 + .13 * float(i)); c += mix(neon(.5), neon(.7), float(i) / 5.) * (smoothstep(w + px(), w, e) * .28 + .0016 / (e + .01)) * (.5 + 1.2 * soft(.08 + .13 * float(i))); }
  c += neon(.8) * shock(g, .8) * .6; return deep(c * .9);
}
