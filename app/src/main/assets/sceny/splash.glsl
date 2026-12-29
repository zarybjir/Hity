// Výbuch barvy: každý úder mrskne na papír barvu s paprsky a kapkami, papír ji pomalu vstřebá.
float splat(vec2 q, float R, float s) {
  float r = length(q), a = atan(q.y, q.x), n = 11. + floor(s * 8.), at = a / (2. * PI) * n, d = r - R * (.44 + .07 * sin(a * 3. + s * 40.) + .05 * sin(a * 7. + s * 9.) + .03 * sin(a * 13. - s * 21.));
  for (int i = -1; i <= 1; i++) { float id = floor(at + .5) + float(i), k = mod(id, n), h = hash(k * 1.3 + floor(s * 999.)), g = hash(k * 2.7 + s * 77.); float f = (at - id - (g - .5) * .7) / n * 2. * PI; vec2 u = r * vec2(cos(f), sin(f)); if (u.x < 0.) continue; float len = R * (.62 + 1.25 * h * h * h), x = clamp((u.x - R * .3) / (len - R * .3), 0., 1.);
    float w = R * (.13 * exp(-x * 4.5) + .012 + .038 * (.4 + g) * smoothstep(.72, 1., x)); d = smin(d, length(vec2(max(u.x - len, 0.), u.y)) - w, R * .09); if (g > .35) d = min(d, length((u - vec2(len + R * (.13 + .25 * g), 0.)) * vec2(.8, 1.)) - R * .045 * h); if (g > .6) d = min(d, length(u - vec2(len + R * (.42 + .4 * h), 0.)) - R * .026 * g); }
  return d;
}
// Vsakuje se po celých stupních jasu, jinak by zaokrouhlování udělalo zrní.
vec3 fade(vec3 a, vec3 b) { if (fract(uTime * 9.) > 9. * uDt) return a; vec3 d = (b - a) * 255.; return a + sign(d) * min(abs(d), floor(1.5 + abs(d) * .008)) / 255.; }
vec3 scene(vec2 p, vec2 uv) {
  float f = min(uDt * 60., 2.), T = tall(), W = wide(); vec3 paper = uBase; vec3 old = prev(p), c = uTime < .12 || old.r + old.g + old.b < .004 ? paper : fade(old, uBase);
  for (int i = 0; i < 20; i++) {
    float age, pw, s; if (i > 13) { age = uTouch[i - 14].w; pw = .45; s = uSlide[i - 14].z; if (age > .3) continue; } else if (i < 8) { vec4 h = uHits[i]; age = h.x; pw = h.y; s = hash(h.z); if (age > .3 || pw < .1) continue; } else { if (uTime > .3) continue; age = uTime; pw = .8; s = hash(float(i) + uSeed); }
    vec2 at = vec2((hash(s * 31.) * 2. - 1.) * W * .95, (hash(s * 57.) * 2. - 1.) * T * .8); if (i > 13) at = uFrom[i - 14].xy; else if (abs(at.x) < uCard * 1.3) at.x += sign(at.x + .001) * uCard * 1.2; float g = 1. - pow(1. - clamp(age / .16, 0., 1.), 3.), R = (.15 + .33 * pw * (.4 + .6 * hash(s * 7.))) * g; vec2 q = (p - at) * rot(s * 6.); if (length(q) > R * 3.) continue;
    float d = splat(q, R, s), m = edge(d); vec3 col = dye(s * 3.); col = mix(col, dye(s * 3. + .16), smoothstep(-R * .5, R * .6, q.x + .3 * R * sin(q.y * 20.))); float lip = smoothstep(-.02, 0., d); col *= 1. - .28 * lip; col += .5 * smoothstep(.55, .9, noise(q * 22. + s * 9.)) * smoothstep(-.004, -.03, d) * vec3(.5); c = mix(c, col, m * .97);
  }
  for (int i = 0; i < 3; i++) { float k = float(i); vec2 u = p * (13. + 9. * k); vec2 id = floor(u) * 1.37 + 3.1; float n = floor(uTime * 2.5 + hash(id + k)), h = hash(id + n * 3.7 + k); if (h > .9985 - .004 * uPart.z) c = mix(c, dye(hash(id + n) * 2.), edge((length(fract(u) - .5) - .32 * hash(id + n + 2.)) / (13. + 9. * k))); }
  return c;
}
