// Hedvábí: průsvitné pruhy, které rozechvívá průběh zvuku.
vec3 scene(vec2 p, vec2 uv) {
  vec3 c = mix(uBase, tint(.05), .5 + .5 * sin(p.x + uMove * .2));
  for (int i = 0; i < 7; i++) {
    float k = float(i), b = (k + .5) / 7., v = trail(b * .8, abs(p.x) * .22), s = soft(b * .8);
    float y = .3 * sin(p.x * (1.1 + .23 * k) + uMove * (.35 + .07 * k) + k * 1.3) + (k - 3.) * .045 + .1 * wav(fract(uv.x * .5 + k * .09)) * uPart.x;
    float w = .02 + .24 * v * (.6 + .5 * s), d = (p.y - y) / w, f = exp(-d * d * 1.8), rim = exp(-pow(abs(abs(d) - .95), 2.) * 60.);
    vec3 col = mix(pick(k), pick(k + 1.), .5 + .5 * sin(p.x * 1.7 + k));
    c = mix(c, col, f * (.3 + .45 * s)); c = mix(c, uD, rim * .5 * v);
  }
  return c;
}
