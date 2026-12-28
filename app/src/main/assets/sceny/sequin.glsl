// SVETLO
// Flitry: látka z tisíců oboustranných flitrů, kterou zvuk hladí a obrací z jedné barvy na druhou.
vec3 scene(vec2 p, vec2 uv) {
  float N = 15.; vec2 g = p * N; g.y /= .62; vec3 c = uBase * .2; float row0 = floor(g.y);
  for (int j = -1; j <= 1; j++) { float row = row0 + float(j), off = mod(row, 2.) * .5; float ix = floor(g.x - off + .5);
    vec2 id = vec2(ix + off, row + .15), at = vec2(id.x, id.y * .62) / N, d = p - at; d *= N; float R = .585; if (dot(d, d) > R * R * 1.7) continue; float h = hash(vec2(ix, row) * 1.37 + 3.), r = length(at), an = atan(at.y, at.x);
    float v = trail(.05 + .85 * abs(fract(an / (2. * PI) * 2. + r * .35 + uMove * .01) * 2. - 1.), clamp(r * .3, 0., 1.)), f = fbm(at * 1.6 + vec2(uMove * .07, uSeed)) * 1.9 - .95 + .28 * sin(at.x * 3. + uMove * .3) + (v - .4) * 1.1 + shock(r, 1.1) * .6 + (h - .5) * .22; float turn = clamp(f * 3.2, -1., 1.), tilt = 1. - abs(turn);
    float sq = mix(1., .42, tilt * tilt); vec2 e = vec2(d.x, (d.y - .4) / sq + .4); float l = length(e) - R; float w = N * px() / sq; float m = smoothstep(w, -w, l) * smoothstep(.04, .07, length(e - vec2(0, .4))); float sh = smoothstep(.22, -.1, length(d - vec2(.04, .16)) - R); c *= 1. - .6 * sh * (1. - m);
    vec2 nn = vec2(h - .5, hash(h * 91.) - .5) * .5 + vec2(.35 * cos(an * 2. + r * 5. - uMove * .4), turn * .55 + .3 * sin(r * 9. - uMove * .7)) + d * .35; vec3 n3 = normalize(vec3(nn, 1.)); float hue = at.x * .16 + at.y * .22; vec3 m1 = turn > 0. ? neon(.1 + .6 * hue) : neon(.6 + .6 * hue) ; m1 = mix(vec3(dot(m1, vec3(.33))), m1, 1.1); float dif = .5 + .5 * dot(n3, normalize(vec3(.4, .6, .7))), sp = pow(max(dot(n3, normalize(vec3(.25 + .3 * sin(uMove * .2), .35, 1.))), 0.), 46.), sp2 = pow(max(dot(n3, normalize(vec3(-.5, -.25, 1.))), 0.), 30.);
    vec3 col = m1 * (.1 + .75 * dif * dif) * (.55 + .9 * v) + (m1 * .7 + .3) * sp * (.6 + 2.2 * v + 1.5 * uBlow.z) + neon(hue + .25) * sp2 * .5; col += (m1 + 1.) * step(.985, hash(vec2(ix, row) * 1.9 + floor(uTime * 6.))) * uPart.z * 1.6; col *= .75 + .45 * smoothstep(-.7, .6, d.y); col *= 1. - .4 * smoothstep(-.09, 0., l); c = mix(c, col, m); }
  return deep(c * 1.5);
}
