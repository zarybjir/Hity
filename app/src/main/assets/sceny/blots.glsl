// Inkoust na papíře: každý úder je kaňka, která se rozpije.
vec3 scene(vec2 p, vec2 uv) {
  float f = uDt * 60., e = .0045; vec2 n = (vec2(noise(p * 13. + uSeed), noise(p * 13. + 40.)) - .5) * .006 * f;
  vec3 c = (prev(p + n) * 2. + prev(p + n + vec2(e, 0)) + prev(p + n - vec2(e, 0)) + prev(p + n + vec2(0, e)) + prev(p + n - vec2(0, e))) / 6.;
  c = mix(c, uBase, .013 * f);
  for (int i = 0; i < 8; i++) {
    vec4 h = uHits[i]; if (h.x > .16) continue;
    vec2 at = vec2((hash(h.z) * 2. - 1.) * wide() * .92, (hash(h.z + 3.) - .5) * .85), d = p - at; float a = atan(d.y, d.x), r = length(d);
    float R = (.08 + .24 * h.y * h.y) * (.45 + 3.4 * h.x), sp = pow(noise(vec2(a * 3.2 + h.z * 9., h.z)), 3.);
    float shape = r - R * (.62 + .5 * noise(vec2(a * 1.6 + 7., h.z * 3.)) + 1.1 * sp); c = mix(c, pick(h.w), edge(shape));
    vec2 g = floor(d * 16.), o = fract(d * 16.) - .5; float dot1 = edge((length(o) - .33 * hash(g + h.z)) / 16.) * step(.72, hash(g * 1.3 + h.z)) * step(r, R * 2.6); c = mix(c, pick(h.w), dot1);
  }
  float y = -.36 + wave(uv.x) * .3 * (.4 + uPart.y) , t = .002 + .012 * band(uv.x * .8);
  return mix(c, uD, .4 * smoothstep(t + .006, t, abs(p.y - y)));
}
