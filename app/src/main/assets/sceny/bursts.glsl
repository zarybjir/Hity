// Ohňostroj: každý úder je jeden výbuch, jeho velikost je síla úderu.
vec3 scene(vec2 p, vec2 uv) {
  vec3 c = mix(uBase, tint(.07), uv.y);
  float sky = 0.;
  for (int i = 0; i < 8; i++) {
    vec4 h = uHits[i]; if (h.x > 1.9) continue;
    vec2 at = vec2((hash(h.z) * 2. - 1.) * wide() * .9, (hash(h.z + 3.) - .4) * .7); vec2 d = p - at; d.y += .22 * h.x * h.x;
    float go = 1. - exp(-h.x * 3.2), fade = smoothstep(1.9, .5, h.x), R = (.2 + .45 * h.y) * go;
    for (int ring = 0; ring < 3; ring++) {
      float q = float(ring), n = 14. + 6. * q, a = atan(d.y, d.x) / (2. * PI) * n + hash(h.z + q), id = floor(a), rr = R * (1. - .3 * q) * (.85 + .3 * hash(id + h.z * 7.));
      float an = (id + .5 - hash(h.z + q)) / n * 2. * PI; vec2 at2 = rr * vec2(cos(an), sin(an));
      float t = length(d - at2), s = (.014 + .012 * h.y) * fade;
      vec2 back = normalize(at2 + 1e-4); float along = dot(d, back), across = abs(dot(d, vec2(-back.y, back.x)));
      float tail = edge(across - .004 * fade) * step(rr * .55, along) * step(along, rr);
      vec3 col = pick(h.w + q); c = mix(c, col, tail * fade * .6); c = mix(c, mix(col, uD, .3), smoothstep(s * 1.3, s * .7, t) * fade);
    }
    sky += exp(-dot(d, d) * 9.) * exp(-h.x * 5.) * h.y; c = mix(c, uD, edge(length(d) - .09 * h.y * exp(-h.x * 9.)));
    c = mix(c, pick(h.w), .3 * exp(-dot(d, d) * 9.) * exp(-h.x * 5.) * h.y);
  }
  float x = uv.x, g = band(abs(p.x) / wide() * .85) * .28; vec2 b = vec2(p.x * 22., 0.); float bar = step(abs(fract(b.x) - .5), .34);
  float v = band(abs((floor(b.x) + .5) / 22.) / wide() * .85) * .3;
  return mix(c, mix(uB, uA, uv.y * 3.), bar * step(uv.y, v));
}
