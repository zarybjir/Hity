// Let nad městem: domy rostou s hudbou, okna se rozsvěcují a rychlost udávají basy.
vec3 scene(vec2 p, vec2 uv) {
  float T = tall(); float fly = uMove * 1.5, bank = .07 * sin(uMove * .21); vec2 q = p * rot(bank); vec3 ro = vec3(.5 * sin(uMove * .17), 1.75 + .12 * uBlow.x + .2 * sin(uMove * .13), fly), rd = normalize(vec3(q.x, q.y - .2, 1.05));
  float up = clamp((q.y + .02) / (T + .1), 0., 1.); vec3 sky = mix(mix(uA, uBase, .25), mix(uBase, uB, .35), pow(up, .6)); float sun = length(p - vec2(0, .05)) - uCard * 1.5; sky = mix(sky, mix(hi(), uA, .15 + .75 * smoothstep(.35, -.15, p.y)), edge(sun) * (1. - .5 * step(.5, fract(p.y * 16.)) * smoothstep(.1, -.2, p.y))); sky += hi() * .14 * exp(-max(sun, 0.) * 4.);
  vec3 c = sky; vec2 cell = floor(ro.xz), st = sign(rd.xz), inv = 1. / max(abs(rd.xz), 1e-4), side = (st * (cell - ro.xz) + st * .5 + .5) * inv; float t = 0.; vec3 n = vec3(0); float tg = rd.y < 0. ? -ro.y / rd.y : 1e3; bool hit = false;
  for (int i = 0; i < 40; i++) {
    float hs = hash(cell + 7.), away = abs(cell.x + .5), b = fract(away * .083 + hs * .22), hh = away < 1. ? 0. : (.3 + .7 * hs + 3.4 * soft(b * .85) * (.2 + .8 * hash(cell + 2.) * hash(cell + 5.))) * smoothstep(.5, 3.5, away + .8); float tn = min(side.x, side.y);
    vec3 a = ro + rd * t; vec2 in0 = fract(a.xz); if (hh > 0.) {
      if (a.y < hh && t > .02) { vec2 f = fract(abs(n.x) > .5 ? a.zy : a.xy); vec2 wn = (abs(n.x) > .5 ? a.zy : a.xy) * vec2(5., 7.); float lit = step(hash(floor(wn) + cell * 3.), .16 + .75 * band(b * .85)); float w = step(.2, fract(wn.x)) * step(fract(wn.x), .8) * step(.25, fract(wn.y)) * step(fract(wn.y), .78) * step(a.y, hh - .06);
        vec3 wall = mix(uBase, pick(floor(hs * 9.)), .3) * (abs(n.x) > .5 ? .55 : .8); float far = exp(-t * .06); w *= smoothstep(26., 6., t); c = mix(wall, mix(hi(), uC, .35), w * (.12 + .88 * lit)); c = mix(sky, c, far); hit = true; break; }
      float th = (hh - ro.y) / rd.y; if (rd.y < 0. && th > t && th < tn) { vec3 a2 = ro + rd * th; vec2 e = abs(fract(a2.xz) - .5); vec3 roof = mix(pick(floor(hs * 9.)), uBase, .25); roof = mix(roof, uD, smoothstep(.44, .46, max(e.x, e.y)) * .5); roof *= 1. - .3 * step(max(e.x, e.y), .22); c = mix(sky, roof, exp(-th * .06)); hit = true; break; }
    }
    if (tg < tn) { vec3 g = ro + rd * tg; vec3 road = mix(uBase, vec3(.06), .45); if (abs(g.x) < 1.) { road = mix(road, uD, step(abs(abs(g.x) - .92), .03) + step(abs(g.x), .025) * step(.5, fract(g.z * .7))); float lane = g.x < 0. ? 1. : -1.; float cz = g.z * .5 + lane * uMove * 1.1, cid = floor(cz); vec2 cf = vec2(abs(abs(g.x) - .48), abs(fract(cz) - .5)); if (hash(cid + lane * 3.) > .35) { road = mix(road, pick(cid), step(cf.x, .2) * step(cf.y, .16)); road = mix(road, uD, step(abs(cf.x - .13), .05) * step(.13, cf.y) * step(cf.y, .17)); } } else road = mix(road, uB, .25); c = mix(sky, road, exp(-tg * .06)); hit = true; break; }
    t = tn; if (side.x < side.y) { side.x += inv.x; cell.x += st.x; n = vec3(1, 0, 0); } else { side.y += inv.y; cell.y += st.y; n = vec3(0, 0, 1); }
  }
  return c;
}
