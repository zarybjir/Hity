// Vitráž: každé sklíčko patří jednomu pásmu a rozsvítí ho světlo za oknem.
vec2 site(vec2 g) { return g + .5 + .42 * (vec2(hash(g + uSeed), hash(g * 1.7 + 5.)) * 2. - 1.) * (.85 + .15 * sin(uTime * .15 + hash(g) * 6.)); }
vec3 scene(vec2 p, vec2 uv) {
  float r = length(p), a = atan(p.y, p.x); vec2 q = vec2(a / PI * 7., log(r + .12) * 3.4 + .2 * sin(a * 3. + uTime * .06)); q.x += 100.; vec2 g = floor(q), b1 = vec2(0); float m = 9.; vec2 ro = vec2(0);
  for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) { vec2 o = g + vec2(x, y), w = vec2(mod(o.x + 100., 14.), o.y); vec2 d = o + (site(w) - w) - q; float l = dot(d, d); if (l < m) { m = l; ro = d; b1 = w; } } float e = 9.;
  for (int y = -2; y <= 2; y++) for (int x = -2; x <= 2; x++) { vec2 o = g + vec2(x, y), w = vec2(mod(o.x + 100., 14.), o.y); vec2 d = o + (site(w) - w) - q; if (dot(d - ro, d - ro) > .0001) e = min(e, dot(.5 * (ro + d), normalize(d - ro))); }
  float h = hash(b1 + 2.), b = clamp(abs(h * 1.3 - .15), .03, .92), v = soft(b), k = band(b); vec3 col = pick(floor(h * 23.)); if (distance(col, uBase) < .3) col = mix(col, uD, .4); float ripple = fbm(p * 9. + b1 * 3.); vec3 lit = col * (.45 + .32 * ripple) + col * 1.05 * v * v + uD * .42 * k * k * smoothstep(.9, 0., m) ; float beam = .85 + .35 * fbm(vec2(a * 3. + uTime * .05, 1.)) * smoothstep(1.8, .1, r); vec3 c = lit * beam;
  float sc = (r + .12) * .28, w = .03 + .006 / max(sc, .05); c = mix(c, uDark > .5 ? shade(.8) : vec3(.1, .1, .12), smoothstep(w + .012, w - .012, e)); c += .3 * hi() * smoothstep(.018, 0., abs(e - w * .45)) * .5; return c;
}
