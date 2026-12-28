// Mýdlová blána: tloušťka vrstvy láme světlo do duhy, basy ji rozvlní a údery po ní pošlou kruhy.
float skin(vec2 p) {
  vec2 q = p * 1.5 + uSeed; float a = 1.; for (int j = 0; j < 6; j++) { q += .75 * sin(q.yx * a * vec2(1.3, 1.1) + vec2(uMove * .17, -uMove * .13) + float(j) * 1.7) / a; a *= 1.55; }
  float r = length(p); return .5 * q.x + .32 * sin(q.y * 1.7) + .25 * sin(q.x * 2.1 + q.y) + .28 * uPart.x * sin(r * 6. - uMove * 1.4) + .5 * shock(r, .75);
}
vec3 scene(vec2 p, vec2 uv) {
  float e = .006, h = skin(p); vec2 g = vec2(skin(p + vec2(e, 0)) - h, skin(p + vec2(0, e)) - h) / e; vec3 n = normalize(vec3(-g * .22, 1.));
  float th = .75 + h * .85 + p.y * .7 + .25 * n.x; vec3 w = .5 + .5 * cos(2. * PI * (th * vec3(1., 1.22, 1.5) + vec3(0, .02, .08))); w = pow(w, vec3(1.7));
  vec3 own = lamp(th * .45) * 1.5; vec3 c = mix(w * (.35 + .65 * dot(own, vec3(.4))), own * (.35 + w), .55);
  float fr = pow(1. - n.z, 1.4), li = max(0., dot(n, normalize(vec3(-.5, .7, .6)))); c *= .16 + 1.1 * fr + .5 * li * li; c *= .55 + .9 * soft(clamp(.1 + .75 * abs(fract(th * .5) * 2. - 1.), 0., 1.));
  float black = smoothstep(.1, .55, .5 + .5 * sin(th * 2.2 + 1.)); c *= .12 + .88 * black; c += (vec3(.9) + own) * pow(max(0., dot(reflect(vec3(0, 0, -1), n), normalize(vec3(-.55, .6, .55)))), 28.) * .9; c += own * .8 * beatAt(p, .3); return film(c * 1.1);
}
