// Hodinový stroj: ozubená kola do sebe zapadají a s každou dobou poskočí o zub.
float wheel(vec2 q, float R, float N, float th) { float a = atan(q.y, q.x) - th, t = cos(a * N), pitchR = .032; return length(q) - R - pitchR * clamp(t * 1.9, -1., 1.) * .5; }
vec4 gear(vec2 q, float R, float N, float th, float k, float v) {
  float d = wheel(q, R, N, th), r = length(q), a = atan(q.y, q.x) - th; vec3 m = mix(pick(k), uBase, .12); float brush = .5 + .5 * sin(atan(q.y, q.x) * 2. + .8); vec3 c = m * (.62 + .5 * brush) * (.95 + .08 * sin(r * 420.));
  float sp = 4. + mod(k, 3.), f = abs(fract(a / (2. * PI) * sp) - .5) * 2. * PI * r / sp; float hole = max(max(R * .36 - r, r - R * .76), .035 + R * .06 - (PI * r / sp - f)); 
  c = mix(c, m * 1.25, smoothstep(.012, .0, abs(d + .02)) * .6); c = mix(c, m * .5, smoothstep(.006, 0., abs(hole)) * .6); float al = edge(d) * (1. - edge(hole)); float hub = r - R * .24; c = mix(c, mix(m, uD, .35 + .5 * v) * (.8 + .4 * brush), edge(hub)); c = mix(c, shade(.7), edge(r - R * .08)); c = mix(c, uD, .7 * edge(abs(r - R * .24) - .004)); al = max(al, edge(hub)); return vec4(c, al);
}
vec3 scene(vec2 p, vec2 uv) {
  float T = tall(), W = wide(); vec3 c = mix(uBase, shade(.45), .5 + .3 * uv.y); vec2 pl = p * vec2(2.2, 2.2); c *= .94 + .08 * noise(p * vec2(4., 160.)); c = mix(c, shade(.6), .6 * smoothstep(.02, .0, abs(fract(pl.x) - .5) - .485));
  float beat = uSpin + .12 * uMove; 
  for (int i = 0; i < 6; i++) { float k = float(i), R = .34 + .16 * hash(k + 3.); vec2 at = vec2((k + .5) / 6. * 2. * W - W, T * (mod(k, 2.) * 1.5 - .75)); vec4 g = gear(p - at, R, floor(R * 60.), beat * .12 * (mod(k, 2.) * 2. - 1.), k + 1., 0.); c = mix(c, mix(g.rgb, uBase, .72) * .75, g.a); }
  float sd = p.x < 0. ? -1. : 1.; vec2 at = vec2(0); float R = uCard * 1.32, N = floor(R * 72.), th = beat * PI * 2. / N; vec2 q = vec2(p.x * sd, p.y);
  if (true) { float base = sd > 0. ? th : PI - th; vec4 sh = gear(q - vec2(.02, -.03), R, N, base, 0., .5); c *= 1. - .45 * sh.a; vec4 g = gear(q, R, N, base, 0., band(.05)); c = mix(c, g.rgb, g.a);
    th = base; for (int i = 1; i < 9; i++) { float k = float(i), R2 = .1 + .13 * hash(k * 2.3 + sd * 3. + floor(uSeed)), N2 = floor(R2 * 72.), v = band(.06 + .1 * k); R2 = N2 / 72.; float dir = (mod(k, 2.) < 1. ? 1. : -1.) * (.35 + .55 * hash(k + sd)); if (abs(at.y) > .02) dir = at.y > 0. ? -abs(dir) : abs(dir); vec2 u = vec2(cos(dir), sin(dir)); float R1 = i == 1 ? N / 72. : R; vec2 a2 = at + u * (R1 + R2 + .004); float N1 = N; th = -th * N1 / N2 + dir * (1. + N1 / N2) + PI + PI / N2; at = a2; R = R2; N = N2; if (at.x > W + .3) break;
      vec2 qq = q - at; if (length(qq) < R + .08) { vec4 s2 = gear(qq - vec2(.015, -.022), R, N, th, k, v); c *= 1. - .4 * s2.a; vec4 g2 = gear(qq, R, N, th, k + (sd > 0. ? 0. : 1.), v); c = mix(c, g2.rgb * (.85 + .35 * v), g2.a); } } }
  for (int i = 0; i < 8; i++) { vec4 h = uHits[i]; if (h.x > .5) continue; for (int j = 0; j < 5; j++) { float k = float(j), an = hash(h.z + k) * 2.4 + .3; vec2 o = vec2(sign(hash(h.z + 1.) - .5) * uCard * 1.45, 0) + vec2(cos(an) * sign(hash(h.z + 1.) - .5), sin(an)) * h.x * (1. + hash(k)) - vec2(0, 2.4 * h.x * h.x); c = mix(c, uD, h.y * smoothstep(.012, .0, length(p - o)) * smoothstep(.5, .1, h.x)); } }
  return c;
}
