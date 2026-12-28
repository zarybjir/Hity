// Sbor příšerek: každá skáče na své pásmo, otevírá pusu, když se zpívá, a kouká na kartičku.
vec3 scene(vec2 p, vec2 uv) {
  float T = tall(), W = wide(); vec3 c = mix(mix(uBase, uB, .3), uBase, uv.y); float ra = atan(p.x, p.y + T * .9) * 9. + uTime * .05; c = mix(c, mix(uBase, uC, .38), smoothstep(-.05, .05, sin(ra * 2.)) * .55);
  for (int row = 0; row < 2; row++) { float fr = float(row), n = floor((row == 0 ? 7.5 : 5.) * W * 2. * .62), sp = 2. * W / n;
    float id0 = floor((p.x + W) / sp);
    for (int j = -1; j <= 1; j++) { float id = id0 + float(j); if (id < 0. || id >= n) continue; float h = hash(id * 1.7 + fr * 31. + floor(uSeed)), h2 = hash(id * 3.1 + fr * 7.), m = abs((id + .5) / n * 2. - 1.), b = .05 + .82 * fract(m * .9 + h * .2);
      float v = mix(soft(b), band(b), .5), jump = v * v * .16 + (.1 + .16 * h2) * uBlow.x, sq = 1. + .3 * (v - soft(b)) + .16 * uBlow.x, size = sp * (.46 + .12 * h2) * (row == 0 ? .95 : 1.02), tallk = (.95 + .85 * h) ;
      float y0 = -T + (row == 0 ? T * .52 : .0) + jump; vec2 q = p - vec2(-W + (id + .5) * sp, y0); q *= rot(.09 * sin(uSpin * PI + id * PI) * (1. - fr * .3)); q.x /= size / clamp(sq, .8, 1.25) ; q.y /= size * clamp(sq, .8, 1.25);
      float a = atan(q.x, q.y - tallk), fur = .045 * sin(a * (26. + floor(h * 9.)) + 2. * sin(q.y * 6.)) * step(.35, h2); float kind = floor(h * 4.);
      float body = kind < 1. ? length(vec2(q.x, max(0., abs(q.y - tallk * .55) - tallk * .4))) - .82 : kind < 2. ? max(abs(q.x), abs(q.y - tallk * .6) / (tallk * .95)) - .72 + .1 * q.x * q.x * q.y : kind < 3. ? length((q - vec2(0, tallk * .62)) * vec2(1., .82 / tallk + .15)) - .86 : length(vec2(q.x * (1. + .28 * (q.y - tallk * .5)), max(0., abs(q.y - tallk * .5) - tallk * .48))) - .74;
      body += fur; float top = tallk + (kind < 1. ? .75 : .72);
      vec2 e1 = vec2(abs(q.x), q.y); float horn = h2 > .66 ? seg(e1, vec2(.38, top - .25), vec2(.62, top + .28)) - .1 * (1. - .5 * smoothstep(top, top + .3, q.y)) : h2 > .33 ? min(seg(e1, vec2(.2, top - .2), vec2(.3 + .1 * v, top + .4)) - .04, length(e1 - vec2(.3 + .1 * v, top + .42)) - .12) : length(e1 - vec2(.62, top - .3)) - .24;
      float arm = seg(e1, vec2(.72, tallk * .5), vec2(1.02, tallk * .5 - .35 + .6 * v + .7 * uBlow.x)) - .1; float all = min(min(body, horn), arm) * size;
      vec3 col = pick(id + fr * 2. + floor(h * 7.)); if (distance(col, uBase) < .35) col = mix(col, uD, .55); if (row == 0) col = mix(col, uBase, .42);
      c = mix(c, c * .72, .5 * smoothstep(.03, 0., all + .0) * (1. - edge(all))); c = mix(c, col * (.86 + .22 * smoothstep(-.2, 1.6, q.y)), edge(all));
      c = mix(c, mix(col, vec3(1), .3), edge(max(length((q - vec2(0, tallk * .25)) * vec2(1., .9)) - .5, body + .12) * size) * .55);
      float eyes = floor(1. + 2.6 * hash(id * 5. + fr)); vec2 look = normalize(-p + vec2(0, .02)) * vec2(1., 1.); float bl = step(.035, fract(uTime * (.17 + .1 * h) + h2)); 
      for (int k = 0; k < 3; k++) { if (float(k) >= eyes) break; vec2 at = vec2((float(k) - (eyes - 1.) * .5) * .56, tallk * .98 + (eyes > 2. && k == 1 ? .2 : 0.)); float er = eyes < 2. ? .36 : .25; vec2 g = q - at; g.y /= mix(.12, 1., bl); c = mix(c, vec3(.99, .98, .94), edge((length(g) - er) * size)); c = mix(c, vec3(.08, .07, .12), edge((length(g - look * er * .4) - er * .5) * size)); c = mix(c, vec3(1), edge((length(g - look * er * .4 - vec2(-.07, .08)) - er * .15) * size)); }
      float op = .05 + .36 * smoothstep(.25, .85, band(.4 + .3 * h)) ; vec2 mq = q - vec2(0, tallk * .98 - .56); float mouth = length(mq * vec2(1., .34 / op)) - .34; float mm = max(mouth, -body - 3.); c = mix(c, vec3(.2, .05, .1), edge(mm * size * .8)); c = mix(c, vec3(.93, .36, .4), edge(max(mm, length(mq - vec2(0, -op * .9)) - .22) * size)); c = mix(c, vec3(1), edge(max(mm, max(abs(abs(mq.x) - .1) - .07, abs(mq.y - op * .95) - .07)) * size)); } }
  return c;
}
