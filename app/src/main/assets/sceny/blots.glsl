// Inkoust na papíře: rázný úder je kaňka, jemný jen kapka. Barva se rozpíjí a zvolna teče.
vec2 drift(vec2 v) { float e = .05; mat2 m = mat2(.8, .6, -.6, .8); v = m * v; float a = fbm(v + m * vec2(0, e)), b = fbm(v - m * vec2(0, e)), c = fbm(v + m * vec2(e, 0)), d = fbm(v - m * vec2(e, 0)); return vec2(a - b, d - c) / (2. * e); }
vec3 scene(vec2 p, vec2 uv) {
  float f = uDt * 60., e = .0045; vec2 n = (drift(p * 3. + uSeed + uTime * .05) * .0011 + drift(p * 9. - uTime * .08) * .0005) * f;
  vec3 c = (prev(p + n) * 2. + prev(p + n + vec2(e, 0)) + prev(p + n - vec2(e, 0)) + prev(p + n + vec2(0, e)) + prev(p + n - vec2(0, e))) / 6.;
  c = mix(c, uBase, .013 * f);
  for (int i = 0; i < 8; i++) {
    vec4 h = uHits[i]; if (h.x > .16) continue;
    vec2 at = vec2((hash(h.z) * 2. - 1.) * wide() * .92, (hash(h.z + 3.) - .5) * .85), d = p - at; float a = atan(d.y, d.x), r = length(d), hard = smoothstep(.2, .55, h.y);
    float R = (.05 + .03 * hard + .24 * h.y * h.y) * (.45 + 3.4 * h.x), sp = pow(noise(vec2(a * 3.2 + h.z * 9., h.z)), 3.);
    float shape = r - R * (.62 + .5 * noise(vec2(a * 1.6 + 7., h.z * 3.)) + 1.1 * sp * hard); c = mix(c, pick(h.w), edge(shape) * mix(.22, 1., hard));
    vec2 g = floor(d * 16.), o = fract(d * 16.) - .5 - .4 * (vec2(hash(g + h.z + 5.), hash(g + h.z + 9.)) - .5); float dot1 = edge((length(o) - .28 * hash(g + h.z)) / 16.) * step(.72, hash(g * 1.3 + h.z)) * step(r, R * 2.6); c = mix(c, pick(h.w), dot1 * hard);
  }
  float y = -.36 + wave(uv.x) * .3 * (.4 + uPart.y) , t = .002 + .012 * band(uv.x * .8);
  return mix(c, uD, .4 * smoothstep(t + .006, t, abs(p.y - y)));
}
