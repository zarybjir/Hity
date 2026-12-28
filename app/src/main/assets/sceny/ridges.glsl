// Hřebeny: každá čára je jeden okamžik skladby, nové vznikají vpředu a odjíždějí dozadu.
vec3 scene(vec2 p, vec2 uv) {
  vec3 c = mix(uBase, tint(.06), uv.y);
  float x = p.x / wide(), H = uRes.y / min(uRes.x, uRes.y);
  float y0 = uv.y * H;
  for (int i = 23; i >= 0; i--) {
    float a = (float(i)) / 23., w = mix(1., .62, a);
    float u = abs(x) / w; if (u > 1.) continue;
    float v = tone(.02 + u * .9, a).r, h = v * v * mix(.62, .22, a) * (.8 + .45 * uBlow.x) * smoothstep(1., .75, u);
    float d = y0 - (mix(.03, .72, pow(a, .8)) * H + h * min(H, 1.3));
    c = mix(c, mix(uBase, ramp(.25 + v * .75), .35 * v), edge(d));
    vec3 line = i == 0 ? uC : mix(uA, uB, a);
    c = mix(c, mix(line, uBase, a * .55), edge(abs(d) - mix(.007, .003, a) * (1. + v)));
  }
  return c;
}
