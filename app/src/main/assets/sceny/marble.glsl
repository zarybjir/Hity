// Tekutý mramor: barvy vlévají údery, proud se hýbe s basy.
vec2 flow(vec2 v) { float e = .03; float a = fbm(v + vec2(0, e)), b = fbm(v - vec2(0, e)), c = fbm(v + vec2(e, 0)), d = fbm(v - vec2(e, 0)); return vec2(a - b, d - c) / (2. * e); }
vec3 scene(vec2 p, vec2 uv) {
  float f = uDt * 60.;
  vec2 q = p - flow(p * 1.7 + uSeed + uMove * .12) * (.0035 + .017 * uPart.x) * f;
  q -= p * .012 * uBlow.x * f;
  vec3 c = prev(q);
  for (int i = 0; i < 8; i++) {
    vec4 h = uHits[i]; if (h.x > .3) continue;
    vec2 at = vec2((hash(h.z) * 2. - 1.) * wide() * .95, hash(h.z + 3.) - .5);
    float a = atan(p.y - at.y, p.x - at.x), d = length(p - at) - (.07 + .95 * h.y * h.x) * (1. + .25 * sin(a * 5. + h.z) * hash(h.z + 5.));
    c = mix(c, pick(h.w), edge(d));
    c = mix(c, shade(.15), edge(abs(d + .035) - .006));
  }
  float y = wave(abs(fract(uv.x) * 2. - 1.)) * .6 * (.3 + uPart.y);
  c = mix(c, pick(uSpin + 2.), .55 * smoothstep(.02, .0, abs(p.y - y)) * smoothstep(.35, .9, uPart.y));
  return mix(c, uBase, .004 * f);
}
