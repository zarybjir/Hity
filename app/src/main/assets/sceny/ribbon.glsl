// SVETLO
// Stuhy: závoj ze sta nití se přetáčí nad vodní hladinou, tam, kde se nitky sejdou, se rozžhaví.
vec3 scene(vec2 p, vec2 uv) {
  float hz = -.2; vec3 c = uBase * uBase * .4; float d = abs(p.y - hz); c += glow(.3) * .03 * exp(-d * 7.) * (.6 + 1.5 * uPart.x) * exp(-abs(p.x) * .5); c += glow(.6) * .05 * fbm(p * 2. + uMove * .05) * exp(-abs(p.y - .1) * 3.);
  if (p.y < hz) { float dp = hz - p.y, per = 1. / (dp + .05); float rp = noise(vec2(p.x * (3. + per * .8), per * 5. + uMove * .7)) * noise(vec2(p.x * (7. + per * 1.7) + 9., per * 9. - uMove)); c += mix(glow(.3), glow(.05), .5 + .5 * sin(p.x * 1.6)) * rp * rp * .55 * exp(-dp * 4.) * (.4 + 1.4 * uPart.y); }
  return c;
}
// TELO 110000
float wavy(float x, float s, float k) { float v = trail(clamp(.05 + .14 * k + .2 * abs(x) * .5, 0., 1.), abs(x) * .16), A = (.07 + .30 * v) * exp(-x * x * .16); float t = uMove * .3; return A * (sin(x * (1.7 + .5 * k) + t + k * 2. + s * 2.6 * sin(x * .8 + t * .4 + k)) + .45 * sin(x * (3.3 - .4 * k) - t * 1.3 + s * 3.4 + k * 4.)); }
void spot(float i) {
  vec3 h = rnd(i); bool dust = i > 104000.; float n = 34., k = mod(i, 3.), j = floor(i / 3.), l = mod(j, n), u = (floor(j / n) + h.x) / 1019., s = (l / (n - 1.) - .5) * 1.;  float x = (u * 2. - 1.) * 2.05;
  float y = .13 + wavy(x, s, k) + .05 * s; vec3 m = mix(glow(.28 + .25 * k + .06 * x), glow(.62 + .22 * k), smoothstep(-.5, .5, s + .3 * sin(x * 1.4 + k))); float v = trail(clamp(.05 + .14 * k + .2 * abs(x) * .5, 0., 1.), abs(x) * .16), edge1 = smoothstep(.40, .5, abs(s)); float w = 1.; 
  if (dust) { x = (h.x * 2. - 1.) * 2.; y = .1 + (h.y - .5) * .75 + .02 * sin(uMove * .4 + h.z * 40.); at = vec2(x, y); if (y < -.18) { at = vec2(9); return; } float z = h.z; size = .0012 + .012 * z * z * z; light = glow(.3 + h.x) * (.05 + .5 * uPart.z * h.y) * .00002 / (size * size) ; soft_ = .3; return; }
  float hz = -.2; bool wet = h.y < .28; if (y < hz) { at = vec2(9); return; } if (wet) { float dp = (y - hz) * .62; float per = 1. / (dp + .05); float rp = noise(vec2(x * 6., per * 6. + uMove * .9)) - .5; x += rp * .05 * (1. + dp * 8.); y = hz - dp - abs(rp) * .02; w = .8 * exp(-dp * 2.2); size = .0020 + .004 * dp; } else size = .00115 + .0011 * abs(x * .4 + s);
  at = vec2(x, y); light = m * (.3 + 2.2 * v * v + 2.4 * edge1) * w * .0000060 / (size * size); soft_ = 1.;
}
